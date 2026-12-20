<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\DeviceToken;
use App\Models\PushNotification;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class NotificationController extends Controller
{
    public function registerToken(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'device_id' => ['required', 'string', 'max:191'],
            'fcm_token' => ['nullable', 'string', 'max:255'],
            'platform' => ['nullable', 'string', 'max:20'],
            'role' => ['nullable', 'string', 'max:30'],
            'city' => ['nullable', 'string', 'max:100'],
            'app_version' => ['nullable', 'string', 'max:30'],
        ]);

        $device = DeviceToken::updateOrCreate(
            ['device_id' => $validated['device_id']],
            [
                'user_id' => $request->user()?->id,
                'fcm_token' => $validated['fcm_token'] ?? null,
                'platform' => $validated['platform'] ?? 'android',
                'role' => $validated['role'] ?? ($request->user()?->role ?? 'jamaah'),
                'city' => $validated['city'] ?? 'Jakarta',
                'app_version' => $validated['app_version'] ?? '1.0.5',
                'last_seen_at' => now(),
            ]
        );

        return response()->json([
            'status' => 'success',
            'device_id' => $device->device_id,
        ]);
    }

    public function pending(Request $request): JsonResponse
    {
        $sinceId = max(0, (int) $request->query('since_id', 0));
        $role = $request->query('role', 'jamaah');
        $city = $request->query('city', '');
        $deviceId = $request->query('device_id');

        if (is_string($deviceId) && $deviceId !== '') {
            DeviceToken::where('device_id', $deviceId)->update([
                'last_seen_at' => now(),
                'city' => $city !== '' ? $city : null,
                'role' => $role !== '' ? $role : 'jamaah',
            ]);
        }

        $query = PushNotification::query()
            ->whereNotNull('sent_at')
            ->forAudience($role, $city)
            ->orderBy('id', 'asc');

        if ($sinceId > 0) {
            $query->where('id', '>', $sinceId);
        } else {
            // First sync: return notifications from the last 24 hours (max 3)
            $query->where('sent_at', '>=', now()->subDay());
        }

        $notifications = $query->limit(10)->get([
            'id',
            'title',
            'body',
            'category',
            'target_type',
            'target_value',
            'sent_at',
        ]);

        return response()->json([
            'status' => 'success',
            'notifications' => $notifications,
            'latest_id' => $notifications->last()?->id ?? $sinceId,
        ]);
    }
}
