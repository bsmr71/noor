<?php

namespace Tests\Feature;

use App\Models\PushNotification;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Http\UploadedFile;
use Tests\TestCase;

class AppReleaseTest extends TestCase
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
        $nonce = 'nonce87654321';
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

    public function test_public_landing_page_renders_with_download_cta(): void
    {
        $this->get(route('landing'))
            ->assertOk()
            ->assertSee('Teman Ibadah Harian yang')
            ->assertSee('Unduh APK Gratis');
    }

    public function test_public_download_page_is_accessible(): void
    {
        $this->get(route('download.page'))
            ->assertOk()
            ->assertSee('Unduh Aplikasi Noor untuk Android')
            ->assertSee('v1.0.7');
    }

    public function test_admin_can_publish_new_release_with_update_notification_and_mobile_api_reflects_it(): void
    {
        $admin = User::factory()->create(['role' => 'admin']);

        $this->actingAs($admin)
            ->post(route('admin.releases.update'), [
                'version' => '1.0.6',
                'version_code' => 6,
                'changelog' => 'Perbaikan performa & fitur baru.',
                'notify_users' => '1',
                'force_update' => '0',
            ])
            ->assertRedirect(route('admin.releases'));

        $this->assertDatabaseHas('push_notifications', [
            'title' => 'Update Baru Noor v1.0.6 Tersedia!',
            'target_type' => 'all',
        ]);
        $this->assertEquals(1, PushNotification::count());

        $apiResponse = $this->withHeaders($this->mobileHeaders('GET', '/app-version'))
            ->getJson('/api/v1/app-version');

        $apiResponse->assertOk()
            ->assertJson([
                'status' => 'success',
                'latest_version' => '1.0.6',
                'latest_version_code' => 6,
                'force_update' => false,
            ]);
    }

    public function test_admin_can_upload_apk_in_chunks_and_reassemble(): void
    {
        $admin = User::factory()->create(['role' => 'admin']);
        $target = public_path('Noor.apk');
        $backup = public_path('Noor.apk.testbak');
        $hadOriginal = is_file($target);

        if ($hadOriginal) {
            rename($target, $backup);
        }

        try {
            $uploadId = 'test_chunk_123456';

            $part0 = UploadedFile::fake()->createWithContent('chunk_0.part', 'HELLO_APK_');
            $part1 = UploadedFile::fake()->createWithContent('chunk_1.part', 'WORLD_1234');

            $this->actingAs($admin)
                ->postJson(route('admin.releases.upload-chunk'), [
                    'upload_id' => $uploadId,
                    'chunk_index' => 1,
                    'total_chunks' => 2,
                    'defer_assemble' => true,
                    'chunk' => $part1,
                ])
                ->assertOk()
                ->assertJson(['status' => 'chunk_received']);

            $this->actingAs($admin)
                ->postJson(route('admin.releases.upload-chunk'), [
                    'upload_id' => $uploadId,
                    'chunk_index' => 0,
                    'total_chunks' => 2,
                    'defer_assemble' => true,
                    'chunk' => $part0,
                ])
                ->assertOk()
                ->assertJson(['status' => 'chunk_received']);

            $this->actingAs($admin)
                ->postJson(route('admin.releases.finalize-upload'), [
                    'upload_id' => $uploadId,
                    'total_chunks' => 2,
                ])
                ->assertOk()
                ->assertJson(['status' => 'completed']);

            $this->assertFileExists($target);
            $this->assertSame('HELLO_APK_WORLD_1234', file_get_contents($target));
        } finally {
            @unlink($target);
            if ($hadOriginal && is_file($backup)) {
                rename($backup, $target);
            }
        }
    }
}
