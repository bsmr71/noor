<?php

namespace App\Http\Controllers;

use App\Models\AppSetting;
use App\Models\PushNotification;
use App\Services\PushNotificationService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\View\View;
use Symfony\Component\HttpFoundation\BinaryFileResponse;

class AppReleaseController extends Controller
{
    public function __construct(private readonly PushNotificationService $pushService) {}

    /**
     * @return array{
     *     version: string,
     *     version_code: int,
     *     changelog: string,
     *     force_update: bool,
     *     download_url: string,
     *     release_date: string,
     *     download_count: int,
     *     apk_exists: bool,
     *     file_size_mb: string|null
     * }
     */
    private function getReleaseData(): array
    {
        $apkPath = public_path('Noor.apk');
        $apkExists = is_file($apkPath);
        $fileSizeMb = $apkExists ? number_format(filesize($apkPath) / 1048576, 1) : null;

        return [
            'version' => (string) AppSetting::get('app_release_version', '1.1.0'),
            'version_code' => (int) AppSetting::get('app_release_version_code', 10),
            'changelog' => (string) AppSetting::get(
                'app_release_changelog',
                "• Redesain menyeluruh UI ke gaya iOS 26/27 Liquid Glass (Frosted BlurView + Specular Border + Ambient Mesh Glow)\n• Floating Liquid Glass Capsule Tab Bar baru dengan animasi sliding glass lens & haptic feedback\n• Perbaikan total Header Beranda 2-tier anti-potong untuk nama kecamatan/kota panjang & profil Admin\n• Penyelarasan tema Liquid Glass & Dark Mode penuh di seluruh 5 tab (Beranda, Al-Qur'an, Katalog, Kiblat, Dzikir)\n• 4 Font Kaligrafi Al-Qur'an offline, Pull-Up Surah berikutnya & Kompas Kiblat True North"
            ),
            'force_update' => (bool) AppSetting::get('app_release_force_update', false),
            'download_url' => (string) AppSetting::get('app_release_download_url', ''),
            'release_date' => (string) AppSetting::get('app_release_date', now()->format('d M Y')),
            'download_count' => (int) AppSetting::get('app_release_downloads', 0),
            'apk_exists' => $apkExists,
            'file_size_mb' => $fileSizeMb,
        ];
    }

    public function landingPage(): View
    {
        return view('landing', [
            'release' => $this->getReleaseData(),
        ]);
    }

    public function publicDownloadPage(): View
    {
        return view('download', [
            'release' => $this->getReleaseData(),
        ]);
    }

    public function downloadApk(): BinaryFileResponse|RedirectResponse
    {
        $release = $this->getReleaseData();
        AppSetting::set('app_release_downloads', $release['download_count'] + 1);

        if ($release['download_url'] !== '') {
            return redirect()->away($release['download_url']);
        }

        $apkPath = public_path('Noor.apk');
        if (! is_file($apkPath)) {
            return redirect()
                ->route('download.page')
                ->with('error', 'File APK belum diunggah di server. Silakan hubungi administrator.');
        }

        $safeVersion = preg_replace('/[^0-9A-Za-z._-]/', '', $release['version']) ?: 'latest';

        return response()->download($apkPath, "Noor-v{$safeVersion}.apk", [
            'Content-Type' => 'application/vnd.android.package-archive',
        ]);
    }

    public function apiVersion(): JsonResponse
    {
        $release = $this->getReleaseData();
        $downloadUrl = $release['download_url'] !== ''
            ? $release['download_url']
            : url('/download/apk');

        return response()->json([
            'status' => 'success',
            'latest_version' => $release['version'],
            'latest_version_code' => $release['version_code'],
            'changelog' => $release['changelog'],
            'force_update' => $release['force_update'],
            'download_url' => $downloadUrl,
            'download_page_url' => url('/download'),
            'release_date' => $release['release_date'],
            'file_size_mb' => $release['file_size_mb'],
        ]);
    }

    public function adminIndex(): View
    {
        return view('admin.releases', [
            'release' => $this->getReleaseData(),
            'fcmConfigured' => $this->pushService->isFcmConfigured(),
        ]);
    }

    public function adminUpdate(Request $request): RedirectResponse
    {
        $validated = $request->validate([
            'version' => ['required', 'string', 'max:30'],
            'version_code' => ['required', 'integer', 'min:1', 'max:999999'],
            'changelog' => ['required', 'string', 'max:2000'],
            'download_url' => ['nullable', 'url', 'max:500'],
            'force_update' => ['nullable', 'boolean'],
            'notify_users' => ['nullable', 'boolean'],
            'apk_file' => ['nullable', 'file', 'max:153600'], // up to 150MB
        ]);

        if ($request->hasFile('apk_file')) {
            $request->file('apk_file')->move(public_path(), 'Noor.apk');
        }

        AppSetting::set('app_release_version', trim($validated['version']));
        AppSetting::set('app_release_version_code', (int) $validated['version_code']);
        AppSetting::set('app_release_changelog', trim($validated['changelog']));
        AppSetting::set('app_release_download_url', trim((string) ($validated['download_url'] ?? '')));
        AppSetting::set('app_release_force_update', $request->boolean('force_update'));
        AppSetting::set('app_release_date', now()->format('d M Y'));

        $message = "Rilis Aplikasi Noor v{$validated['version']} (Build {$validated['version_code']}) berhasil disimpan.";

        if ($request->boolean('notify_users')) {
            $notification = PushNotification::create([
                'title' => "Update Baru Noor v{$validated['version']} Tersedia!",
                'body' => 'Versi terbaru aplikasi Noor telah rilis. Unduh sekarang di noor.bsmrlab.com/download untuk mendapatkan fitur & perbaikan terbaru.',
                'category' => 'info',
                'target_type' => 'all',
                'target_value' => null,
                'created_by' => $request->user()?->id,
            ]);

            $dispatchResult = $this->pushService->dispatch($notification);
            $modeLabel = $dispatchResult['mode'] === 'hybrid'
                ? "FCM ({$dispatchResult['fcm_sent']} terkirim) + Polling"
                : 'Polling Background Service';

            $message .= " Notifikasi update berhasil dikirim ke semua pengguna via {$modeLabel}.";
        }

        return redirect()
            ->route('admin.releases')
            ->with('success', $message);
    }

    public function uploadChunk(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'upload_id' => ['required', 'string', 'regex:/^[A-Za-z0-9_-]{8,64}$/'],
            'chunk_index' => ['required', 'integer', 'min:0'],
            'total_chunks' => ['required', 'integer', 'min:1', 'max:500'],
            'chunk' => ['required', 'file', 'max:5120'],
            'defer_assemble' => ['nullable', 'boolean'],
        ]);

        $uploadId = $validated['upload_id'];
        $chunkIndex = (int) $validated['chunk_index'];
        $totalChunks = (int) $validated['total_chunks'];
        $deferAssemble = $request->boolean('defer_assemble');

        $chunkDir = storage_path("app/apk_chunks/{$uploadId}");
        if (! is_dir($chunkDir)) {
            mkdir($chunkDir, 0755, true);
        }

        $request->file('chunk')->move($chunkDir, "part_{$chunkIndex}");

        if ($deferAssemble || $chunkIndex + 1 < $totalChunks) {
            return response()->json([
                'status' => 'chunk_received',
                'chunk_index' => $chunkIndex,
                'total_chunks' => $totalChunks,
            ]);
        }

        return $this->assembleChunks($uploadId, $totalChunks);
    }

    public function finalizeUpload(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'upload_id' => ['required', 'string', 'regex:/^[A-Za-z0-9_-]{8,64}$/'],
            'total_chunks' => ['required', 'integer', 'min:1', 'max:500'],
        ]);

        return $this->assembleChunks($validated['upload_id'], (int) $validated['total_chunks']);
    }

    private function assembleChunks(string $uploadId, int $totalChunks): JsonResponse
    {
        $chunkDir = storage_path("app/apk_chunks/{$uploadId}");
        $tempTarget = public_path("Noor.apk.tmp.{$uploadId}");
        $finalTarget = public_path('Noor.apk');

        $out = fopen($tempTarget, 'wb');
        if ($out === false) {
            return response()->json(['status' => 'error', 'message' => 'Gagal membuat file APK sementara.'], 500);
        }

        try {
            for ($i = 0; $i < $totalChunks; $i++) {
                $partPath = "{$chunkDir}/part_{$i}";
                if (! is_file($partPath)) {
                    fclose($out);
                    @unlink($tempTarget);

                    return response()->json([
                        'status' => 'error',
                        'message' => "Chunk ke-{$i} tidak ditemukan.",
                    ], 422);
                }

                $in = fopen($partPath, 'rb');
                if ($in !== false) {
                    stream_copy_to_stream($in, $out);
                    fclose($in);
                }
                @unlink($partPath);
            }
        } finally {
            if (is_resource($out)) {
                fclose($out);
            }
            @rmdir($chunkDir);
        }

        if (is_file($finalTarget)) {
            @unlink($finalTarget);
        }
        rename($tempTarget, $finalTarget);

        $fileSizeMb = number_format(filesize($finalTarget) / 1048576, 1);

        return response()->json([
            'status' => 'completed',
            'file_size_mb' => $fileSizeMb,
            'message' => "File APK ({$fileSizeMb} MB) berhasil diunggah dan digabungkan.",
        ]);
    }
}
