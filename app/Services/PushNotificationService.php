<?php

namespace App\Services;

use App\Models\DeviceToken;
use App\Models\PushNotification;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;

class PushNotificationService
{
    public function isFcmConfigured(): bool
    {
        $path = $this->resolveCredentialsPath();

        return $path !== null && is_file($path) && is_readable($path);
    }

    /**
     * Dispatch a PushNotification via FCM v1 (if configured) and persist for polling fallback.
     *
     * @return array{mode: string, fcm_sent: int, fcm_failed: int}
     */
    public function dispatch(PushNotification $notification): array
    {
        $sent = 0;
        $failed = 0;
        $mode = 'polling';

        if ($this->isFcmConfigured()) {
            $credentials = $this->loadCredentials();
            $accessToken = $credentials !== null ? $this->fetchAccessToken($credentials) : null;

            if ($accessToken !== null && ! empty($credentials['project_id'])) {
                $mode = 'hybrid';
                $tokens = $this->resolveTargetTokens($notification);
                $endpoint = sprintf(
                    'https://fcm.googleapis.com/v1/projects/%s/messages:send',
                    $credentials['project_id']
                );

                foreach ($tokens as $token) {
                    try {
                        $response = Http::withToken($accessToken)
                            ->timeout(8)
                            ->post($endpoint, [
                                'message' => [
                                    'token' => $token,
                                    'notification' => [
                                        'title' => $notification->title,
                                        'body' => $notification->body,
                                    ],
                                    'data' => [
                                        'notification_id' => (string) $notification->id,
                                        'category' => (string) $notification->category,
                                        'title' => (string) $notification->title,
                                        'body' => (string) $notification->body,
                                    ],
                                    'android' => [
                                        'priority' => 'HIGH',
                                        'notification' => [
                                            'channel_id' => 'noor_broadcast_alerts',
                                        ],
                                    ],
                                ],
                            ]);

                        if ($response->successful()) {
                            $sent++;
                        } else {
                            $failed++;
                        }
                    } catch (\Throwable $e) {
                        $failed++;
                        Log::warning('FCM send failed', ['error' => $e->getMessage()]);
                    }
                }
            }
        }

        $notification->update([
            'delivery_mode' => $mode,
            'fcm_sent_count' => $sent,
            'fcm_failed_count' => $failed,
            'sent_at' => now(),
        ]);

        return [
            'mode' => $mode,
            'fcm_sent' => $sent,
            'fcm_failed' => $failed,
        ];
    }

    /**
     * @return array<int, string>
     */
    private function resolveTargetTokens(PushNotification $notification): array
    {
        $query = DeviceToken::query()->whereNotNull('fcm_token')->where('fcm_token', '!=', '');

        if ($notification->target_type === 'role' && ! empty($notification->target_value)) {
            $query->whereRaw('LOWER(role) = ?', [strtolower($notification->target_value)]);
        } elseif ($notification->target_type === 'city' && ! empty($notification->target_value)) {
            $query->whereRaw('INSTR(LOWER(city), LOWER(?)) > 0', [$notification->target_value]);
        }

        return $query->pluck('fcm_token')->unique()->values()->all();
    }

    private function resolveCredentialsPath(): ?string
    {
        $configured = config('services.fcm.credentials_path') ?: env('FIREBASE_CREDENTIALS');
        if (! is_string($configured) || trim($configured) === '') {
            $defaultPath = storage_path('app/firebase-credentials.json');

            return is_file($defaultPath) ? $defaultPath : null;
        }

        if (is_file($configured)) {
            return $configured;
        }

        $baseResolved = base_path($configured);

        return is_file($baseResolved) ? $baseResolved : null;
    }

    /**
     * @return array<string, mixed>|null
     */
    private function loadCredentials(): ?array
    {
        $path = $this->resolveCredentialsPath();
        if ($path === null) {
            return null;
        }

        $decoded = json_decode((string) file_get_contents($path), true);

        return is_array($decoded) ? $decoded : null;
    }

    /**
     * @param  array<string, mixed>  $credentials
     */
    private function fetchAccessToken(array $credentials): ?string
    {
        if (empty($credentials['client_email']) || empty($credentials['private_key'])) {
            return null;
        }

        return Cache::remember('noor_fcm_oauth_token', 3000, function () use ($credentials): ?string {
            $now = time();
            $header = $this->base64UrlEncode((string) json_encode(['alg' => 'RS256', 'typ' => 'JWT']));
            $claim = $this->base64UrlEncode((string) json_encode([
                'iss' => $credentials['client_email'],
                'scope' => 'https://www.googleapis.com/auth/firebase.messaging',
                'aud' => 'https://oauth2.googleapis.com/token',
                'iat' => $now,
                'exp' => $now + 3600,
            ]));

            $signingInput = $header.'.'.$claim;
            $signature = '';
            $signed = openssl_sign($signingInput, $signature, $credentials['private_key'], OPENSSL_ALGO_SHA256);

            if (! $signed) {
                return null;
            }

            $jwt = $signingInput.'.'.$this->base64UrlEncode($signature);

            try {
                $response = Http::asForm()->timeout(8)->post('https://oauth2.googleapis.com/token', [
                    'grant_type' => 'urn:ietf:params:oauth:grant-type:jwt-bearer',
                    'assertion' => $jwt,
                ]);

                if ($response->successful()) {
                    return $response->json('access_token');
                }
            } catch (\Throwable $e) {
                Log::warning('FCM OAuth token exchange failed', ['error' => $e->getMessage()]);
            }

            return null;
        });
    }

    private function base64UrlEncode(string $data): string
    {
        return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
    }
}
