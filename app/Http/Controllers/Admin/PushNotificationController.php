<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\DeviceToken;
use App\Models\PushNotification;
use App\Services\PushNotificationService;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\View\View;

class PushNotificationController extends Controller
{
    public function __construct(private readonly PushNotificationService $pushService) {}

    public function index(): View
    {
        $notifications = PushNotification::query()
            ->with('creator')
            ->latest()
            ->limit(50)
            ->get();

        $totalDevices = DeviceToken::count();
        $fcmDevices = DeviceToken::whereNotNull('fcm_token')->where('fcm_token', '!=', '')->count();
        $fcmConfigured = $this->pushService->isFcmConfigured();
        $knownCities = DeviceToken::whereNotNull('city')
            ->where('city', '!=', '')
            ->distinct()
            ->pluck('city')
            ->sort()
            ->values();

        return view('admin.notifications', [
            'notifications' => $notifications,
            'totalDevices' => $totalDevices,
            'fcmDevices' => $fcmDevices,
            'fcmConfigured' => $fcmConfigured,
            'knownCities' => $knownCities,
        ]);
    }

    public function store(Request $request): RedirectResponse
    {
        $validated = $request->validate([
            'title' => ['required', 'string', 'max:140'],
            'body' => ['required', 'string', 'max:1000'],
            'category' => ['required', 'in:pengumuman,kajian,info'],
            'target_type' => ['required', 'in:all,role,city'],
            'target_value' => ['nullable', 'string', 'max:100'],
        ]);

        if ($validated['target_type'] !== 'all' && empty($validated['target_value'])) {
            return back()
                ->withInput()
                ->withErrors(['target_value' => 'Target peran atau kota wajib diisi jika bukan Semua Pengguna.']);
        }

        $notification = PushNotification::create([
            'title' => $validated['title'],
            'body' => $validated['body'],
            'category' => $validated['category'],
            'target_type' => $validated['target_type'],
            'target_value' => $validated['target_type'] === 'all' ? null : trim((string) $validated['target_value']),
            'created_by' => $request->user()?->id,
        ]);

        $result = $this->pushService->dispatch($notification);

        $modeLabel = $result['mode'] === 'hybrid'
            ? "FCM ({$result['fcm_sent']} terkirim) + Polling Offline"
            : 'Polling Background Service (FCM belum dikonfigurasi)';

        return redirect()
            ->route('admin.notifications')
            ->with('success', "Broadcast \"{$notification->title}\" berhasil dijadwalkan & dikirim via {$modeLabel}.");
    }

    public function destroy(int $id): RedirectResponse
    {
        PushNotification::findOrFail($id)->delete();

        return redirect()
            ->route('admin.notifications')
            ->with('success', 'Riwayat notifikasi berhasil dihapus.');
    }
}
