@extends('layouts.admin')

@section('title', 'Rilis Aplikasi & Unduh APK')

@section('breadcrumb')
    <div class="flex items-center gap-2 text-xs text-on-surface-variant">
        <a href="{{ route('admin.dashboard') }}" class="hover:text-primary transition-colors">Dashboard</a>
        <span>/</span>
        <span class="font-semibold text-primary">Rilis & Unduh APK</span>
    </div>
@endsection

@section('content')
    <div class="space-y-6">
        <div class="flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
                <h1 class="font-headline-md text-headline-md text-primary font-bold">Rilis Aplikasi Android & Notifikasi Update</h1>
                <p class="font-body-sm text-body-sm text-on-surface-variant mt-1">
                    Kelola versi APK terbaru di halaman publik <code>/download</code> dan kirim notifikasi update otomatis ke semua pengguna.
                </p>
            </div>
            <a href="{{ route('download.page') }}" target="_blank"
                class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-surface-container-lowest border border-surface-container-high text-primary font-bold text-xs hover:bg-surface-container-high transition-colors">
                <span class="material-symbols-outlined text-[18px]">open_in_new</span>
                <span>Lihat Halaman Download Publik</span>
            </a>
        </div>

        @if(session('success'))
            <div class="p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-900 text-sm flex items-center gap-3">
                <span class="material-symbols-outlined text-emerald-600">check_circle</span>
                <span>{{ session('success') }}</span>
            </div>
        @endif

        @if($errors->any())
            <div class="p-4 rounded-2xl bg-rose-50 border border-rose-200 text-rose-900 text-sm">
                @foreach($errors->all() as $error)
                    <p>{{ $error }}</p>
                @endforeach
            </div>
        @endif

        <!-- Stats -->
        <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div class="rounded-2xl bg-surface-container-lowest p-5 border border-surface-container-high shadow-xs">
                <span class="text-xs font-bold text-on-surface-variant uppercase tracking-wider">Versi Aktif Saat Ini</span>
                <p class="text-2xl font-extrabold text-primary mt-2">v{{ $release['version'] }} <span class="text-sm font-semibold text-on-surface-variant">(Build {{ $release['version_code'] }})</span></p>
                <p class="text-xs text-on-surface-variant mt-1">Dirilis: {{ $release['release_date'] }}</p>
            </div>

            <div class="rounded-2xl bg-surface-container-lowest p-5 border border-surface-container-high shadow-xs">
                <span class="text-xs font-bold text-on-surface-variant uppercase tracking-wider">Status File APK Server</span>
                <p class="text-lg font-extrabold mt-2 {{ $release['apk_exists'] ? 'text-emerald-700' : 'text-amber-700' }}">
                    {{ $release['apk_exists'] ? "Tersedia ({$release['file_size_mb']} MB)" : 'Belum diunggah (public/Noor.apk)' }}
                </p>
                <p class="text-xs text-on-surface-variant mt-1">Lokasi: <code>public/Noor.apk</code></p>
            </div>

            <div class="rounded-2xl bg-surface-container-lowest p-5 border border-surface-container-high shadow-xs">
                <span class="text-xs font-bold text-on-surface-variant uppercase tracking-wider">Total Unduhan APK</span>
                <p class="text-2xl font-extrabold text-primary mt-2">{{ number_format($release['download_count']) }}</p>
                <p class="text-xs text-on-surface-variant mt-1">Via <code>/download/apk</code></p>
            </div>
        </div>

        <!-- Release Update Form -->
        <div class="rounded-2xl bg-surface-container-lowest p-6 border border-surface-container-high shadow-xs max-w-3xl">
            <h2 class="font-headline-sm text-headline-sm text-primary font-bold mb-1">Publikasikan Update Versi Baru</h2>
            <p class="text-xs text-on-surface-variant mb-5">
                Naikkan <strong>Version Code</strong> (misal dari 5 ke 6) agar aplikasi di HP pengguna otomatis menampilkan popup update baru.
            </p>

            <form action="{{ route('admin.releases.update') }}" method="POST" enctype="multipart/form-data" class="space-y-4">
                @csrf
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                        <label for="version" class="block text-xs font-bold text-primary mb-1">Nama Versi (Version Name)</label>
                        <input id="version" name="version" type="text" value="{{ old('version', $release['version']) }}" required
                            placeholder="Contoh: 1.0.6"
                            class="w-full h-10 px-3 rounded-xl bg-surface-container-low border border-surface-container-high text-sm text-on-surface focus:outline-none focus:border-primary" />
                    </div>
                    <div>
                        <label for="version_code" class="block text-xs font-bold text-primary mb-1">Build Number (Version Code)</label>
                        <input id="version_code" name="version_code" type="number" min="1" value="{{ old('version_code', $release['version_code']) }}" required
                            placeholder="Contoh: 6"
                            class="w-full h-10 px-3 rounded-xl bg-surface-container-low border border-surface-container-high text-sm text-on-surface focus:outline-none focus:border-primary" />
                    </div>
                </div>

                <div>
                    <label for="changelog" class="block text-xs font-bold text-primary mb-1">Catatan Pembaruan (Changelog)</label>
                    <textarea id="changelog" name="changelog" rows="5" required
                        class="w-full p-3 rounded-xl bg-surface-container-low border border-surface-container-high text-sm text-on-surface focus:outline-none focus:border-primary">{{ old('changelog', $release['changelog']) }}</textarea>
                </div>

                <div>
                    <label for="apk_file" class="block text-xs font-bold text-primary mb-1">Upload File APK Baru (Opsional — Maks 150 MB)</label>
                    <input id="apk_file" name="apk_file" type="file" accept=".apk"
                        class="w-full p-2.5 rounded-xl bg-surface-container-low border border-surface-container-high text-xs text-on-surface" />
                    <p class="text-[11px] text-outline mt-1">Atau Anda juga bisa mengunggah manual via File Manager cPanel ke <code>public/Noor.apk</code>.</p>
                </div>

                <div>
                    <label for="download_url" class="block text-xs font-bold text-primary mb-1">URL Download Eksternal (Opsional)</label>
                    <input id="download_url" name="download_url" type="url" value="{{ old('download_url', $release['download_url']) }}"
                        placeholder="Kosongkan untuk menggunakan file public/Noor.apk di server ini"
                        class="w-full h-10 px-3 rounded-xl bg-surface-container-low border border-surface-container-high text-sm text-on-surface focus:outline-none focus:border-primary" />
                </div>

                <div class="p-4 rounded-xl bg-surface-container-low border border-surface-container-high space-y-3">
                    <label class="flex items-center gap-2.5 cursor-pointer">
                        <input type="checkbox" name="notify_users" value="1" checked class="w-4 h-4 rounded text-primary">
                        <span class="text-xs font-bold text-primary">
                            Kirim Push Notification "Update Baru Tersedia!" ke semua pengguna Android
                            <span class="font-normal text-on-surface-variant">({{ $fcmConfigured ? 'FCM v1 Instan + Polling' : 'Polling Background' }})</span>
                        </span>
                    </label>

                    <label class="flex items-center gap-2.5 cursor-pointer">
                        <input type="checkbox" name="force_update" value="1" {{ old('force_update', $release['force_update']) ? 'checked' : '' }} class="w-4 h-4 rounded text-rose-600">
                        <span class="text-xs font-medium text-on-surface-variant">
                            Tandai sebagai Update Penting / Wajib (popup di HP tidak bisa ditutup sebelum update)
                        </span>
                    </label>
                </div>

                <button type="submit"
                    class="w-full h-11 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm shadow-md transition-all flex items-center justify-center gap-2 cursor-pointer">
                    <span class="material-symbols-outlined text-[18px]">publish</span>
                    <span>Simpan Rilis & Terbitkan Update</span>
                </button>
            </form>
        </div>
    </div>
@endsection
