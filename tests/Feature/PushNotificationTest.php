<?php

namespace Tests\Feature;

use App\Models\PushNotification;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\TestCase;

class PushNotificationTest extends TestCase
{
    use RefreshDatabase;

    /**
     * @return array<string, string>
     */
    private function mobileHeaders(string $method, string $endpoint): array
    {
        $appId = (string) config('mobile_api.app_id', 'com.noor.islamicapp');
        $platform = 'android';
        $timestamp = (string) time();
        $nonce = 'nonce12345678';
        $secret = (string) config('mobile_api.secret', '');
        $normalizedEndpoint = '/'.ltrim($endpoint, '/');
        $canonicalPayload = implode('|', [
            $appId,
            $platform,
            $timestamp,
            $nonce,
            strtoupper($method),
            $normalizedEndpoint,
        ]);

        return [
            'Accept' => 'application/json',
            'X-Noor-Client' => 'noor-mobile-native',
            'X-Noor-Platform' => $platform,
            'X-Noor-App-Id' => $appId,
            'X-Noor-Timestamp' => $timestamp,
            'X-Noor-Nonce' => $nonce,
            'X-Noor-Signature' => hash_hmac('sha256', $canonicalPayload, $secret),
        ];
    }

    public function test_mobile_client_can_register_device_token(): void
    {
        $response = $this->withHeaders($this->mobileHeaders('POST', '/notifications/register-token'))
            ->postJson('/api/v1/notifications/register-token', [
                'device_id' => 'android-device-001',
                'fcm_token' => 'fcm-token-abc',
                'platform' => 'android',
                'role' => 'jamaah',
                'city' => 'Kab. Bogor (Cibinong)',
                'app_version' => '1.0.5',
            ]);

        $response->assertOk()
            ->assertJson([
                'status' => 'success',
                'device_id' => 'android-device-001',
            ]);

        $this->assertDatabaseHas('device_tokens', [
            'device_id' => 'android-device-001',
            'role' => 'jamaah',
            'city' => 'Kab. Bogor (Cibinong)',
        ]);
    }

    public function test_admin_can_send_broadcast_and_mobile_receives_targeted_pending_notifications(): void
    {
        $admin = User::factory()->create(['role' => 'admin']);

        $this->actingAs($admin)
            ->post(route('admin.notifications.store'), [
                'title' => 'Kajian Subuh Bogor',
                'body' => 'Hadirilah kajian subuh besok di Masjid Raya.',
                'category' => 'kajian',
                'target_type' => 'city',
                'target_value' => 'Bogor',
            ])
            ->assertRedirect(route('admin.notifications'));

        $this->actingAs($admin)
            ->post(route('admin.notifications.store'), [
                'title' => 'Khusus Ustadz',
                'body' => 'Rapat koordinasi jadwal khutbah.',
                'category' => 'pengumuman',
                'target_type' => 'role',
                'target_value' => 'ustadz',
            ])
            ->assertRedirect(route('admin.notifications'));

        $this->assertEquals(2, PushNotification::count());

        // Jamaah in Bogor should only see the Bogor notification
        $bogorResponse = $this->withHeaders($this->mobileHeaders('GET', '/notifications/pending'))
            ->getJson('/api/v1/notifications/pending?role=jamaah&city=Kab.+Bogor');

        $bogorResponse->assertOk();
        $titles = collect($bogorResponse->json('notifications'))->pluck('title')->all();
        $this->assertSame(['Kajian Subuh Bogor'], $titles);

        // Ustadz in Jakarta should only see the Ustadz notification
        $ustadzResponse = $this->withHeaders($this->mobileHeaders('GET', '/notifications/pending'))
            ->getJson('/api/v1/notifications/pending?role=ustadz&city=Jakarta');

        $ustadzResponse->assertOk();
        $ustadzTitles = collect($ustadzResponse->json('notifications'))->pluck('title')->all();
        $this->assertSame(['Khusus Ustadz'], $ustadzTitles);
    }

    public function test_admin_can_view_and_delete_push_notifications(): void
    {
        $admin = User::factory()->create(['role' => 'admin']);
        $notif = PushNotification::create([
            'title' => 'Pengumuman Umum',
            'body' => 'Selamat menunaikan ibadah sholat.',
            'category' => 'pengumuman',
            'target_type' => 'all',
            'sent_at' => now(),
        ]);

        $this->actingAs($admin)
            ->get(route('admin.notifications'))
            ->assertOk()
            ->assertSee('Pengumuman Umum');

        $this->actingAs($admin)
            ->delete(route('admin.notifications.destroy', $notif->id))
            ->assertRedirect(route('admin.notifications'));

        $this->assertDatabaseMissing('push_notifications', ['id' => $notif->id]);
    }
}
