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

            <form id="releaseForm" action="{{ route('admin.releases.update') }}" method="POST" enctype="multipart/form-data" class="space-y-4">
                @csrf
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                        <label for="version" class="block text-xs font-bold text-primary mb-1.5">Nama Versi (Version Name) <span class="text-rose-500">*</span></label>
                        <input id="version" name="version" type="text" value="{{ old('version', $release['version']) }}" required
                            placeholder="Contoh: 1.0.6"
                            class="w-full h-10 px-3.5 rounded-xl bg-surface-container-low border {{ $errors->has('version') ? 'border-rose-500 ring-1 ring-rose-500' : 'border-surface-container-high' }} text-sm text-on-surface focus:outline-none focus:border-primary" />
                        @error('version')
                            <p class="mt-1 text-[11px] font-semibold text-rose-600">{{ $message }}</p>
                        @enderror
                    </div>
                    <div>
                        <label for="version_code" class="block text-xs font-bold text-primary mb-1.5">Build Number (Version Code) <span class="text-rose-500">*</span></label>
                        <input id="version_code" name="version_code" type="number" min="1" value="{{ old('version_code', $release['version_code']) }}" required
                            placeholder="Contoh: 6"
                            class="w-full h-10 px-3.5 rounded-xl bg-surface-container-low border {{ $errors->has('version_code') ? 'border-rose-500 ring-1 ring-rose-500' : 'border-surface-container-high' }} text-sm text-on-surface focus:outline-none focus:border-primary" />
                        @error('version_code')
                            <p class="mt-1 text-[11px] font-semibold text-rose-600">{{ $message }}</p>
                        @enderror
                    </div>
                </div>

                <div>
                    <label for="changelog" class="block text-xs font-bold text-primary mb-1.5">Catatan Pembaruan (Changelog) <span class="text-rose-500">*</span></label>
                    <textarea id="changelog" name="changelog" rows="5" required
                        class="w-full p-3.5 rounded-xl bg-surface-container-low border {{ $errors->has('changelog') ? 'border-rose-500 ring-1 ring-rose-500' : 'border-surface-container-high' }} text-sm text-on-surface focus:outline-none focus:border-primary">{{ old('changelog', $release['changelog']) }}</textarea>
                    @error('changelog')
                        <p class="mt-1 text-[11px] font-semibold text-rose-600">{{ $message }}</p>
                    @enderror
                </div>

                <div>
                    <label for="apk_file" class="block text-xs font-bold text-primary mb-1.5">Upload File APK Baru (4x Paralel Chunk 1.5 MB — Cepat &amp; Anti 413)</label>
                    <input id="apk_file" name="apk_file" type="file" accept=".apk"
                        class="w-full p-2.5 rounded-xl bg-surface-container-low border border-surface-container-high text-xs text-on-surface" />
                    <p class="text-[11px] text-outline mt-1">
                        File besar (70–150 MB) otomatis dipecah menjadi potongan kecil <strong>1.5 MB</strong> agar aman melewati batas upload server &amp; Cloudflare.
                    </p>

                    <!-- Animated Chunk Upload Progress Card -->
                    <div id="chunkProgressCard" class="hidden mt-3 p-4 rounded-2xl bg-emerald-50/90 border border-emerald-200 space-y-2.5">
                        <div class="flex items-center justify-between gap-2">
                            <div class="flex items-center gap-2">
                                <span id="chunkSpinner" class="w-4 h-4 rounded-full border-2 border-primary border-t-transparent animate-spin inline-block"></span>
                                <span id="chunkStatusText" class="text-xs font-bold text-primary">Menyiapkan unggahan APK...</span>
                            </div>
                            <span id="chunkPercentBadge" class="px-2.5 py-0.5 rounded-full bg-primary text-white text-xs font-extrabold tabular-nums">0%</span>
                        </div>

                        <div class="w-full h-3.5 rounded-full bg-emerald-950/10 overflow-hidden p-0.5">
                            <div id="chunkProgressBar"
                                class="h-full rounded-full transition-all duration-300 ease-out chunk-bar-animated"
                                style="width: 0%;"></div>
                        </div>

                        <div class="flex items-center justify-between text-[11px] text-emerald-900/80 font-medium">
                            <span id="chunkDetailText">Chunk 0 / 0 • 0.0 MB / 0.0 MB</span>
                            <span id="chunkSpeedText">0.0 MB/s</span>
                        </div>
                    </div>

                    <div id="chunkErrorBox" class="hidden mt-3 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-medium"></div>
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
                            @if($fcmConfigured)
                                <span class="font-semibold text-emerald-700">(FCM v1 Instan + Polling ✓)</span>
                            @else
                                <span class="font-normal text-amber-700">(Polling Background • <a href="{{ route('admin.notifications') }}" class="underline font-bold">Aktifkan FCM Instan ›</a>)</span>
                            @endif
                        </span>
                    </label>

                    <label class="flex items-center gap-2.5 cursor-pointer">
                        <input type="checkbox" name="force_update" value="1" {{ old('force_update', $release['force_update']) ? 'checked' : '' }} class="w-4 h-4 rounded text-rose-600">
                        <span class="text-xs font-medium text-on-surface-variant">
                            Tandai sebagai Update Penting / Wajib (popup di HP tidak bisa ditutup sebelum update)
                        </span>
                    </label>
                </div>

                <button id="submitReleaseBtn" type="submit"
                    class="w-full h-11 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm shadow-md transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed">
                    <span class="material-symbols-outlined text-[18px]">publish</span>
                    <span id="submitReleaseBtnText">Simpan Rilis &amp; Terbitkan Update</span>
                </button>
            </form>
        </div>
    </div>

    <style>
        @keyframes chunkStripeMove {
            0% { background-position: 0 0; }
            100% { background-position: 40px 0; }
        }
        .chunk-bar-animated {
            background-image: linear-gradient(
                135deg,
                #002721 25%,
                #0d6b56 25%,
                #0d6b56 50%,
                #fe932c 50%,
                #fe932c 75%,
                #0d6b56 75%,
                #0d6b56 100%
            );
            background-size: 40px 40px;
            animation: chunkStripeMove 1s linear infinite;
        }
    </style>

    <script>
        (function () {
            const form = document.getElementById('releaseForm');
            const fileInput = document.getElementById('apk_file');
            const submitBtn = document.getElementById('submitReleaseBtn');
            const submitBtnText = document.getElementById('submitReleaseBtnText');
            const progressCard = document.getElementById('chunkProgressCard');
            const progressBar = document.getElementById('chunkProgressBar');
            const percentBadge = document.getElementById('chunkPercentBadge');
            const statusText = document.getElementById('chunkStatusText');
            const detailText = document.getElementById('chunkDetailText');
            const speedText = document.getElementById('chunkSpeedText');
            const spinner = document.getElementById('chunkSpinner');
            const errorBox = document.getElementById('chunkErrorBox');

            const CHUNK_SIZE = Math.floor(1.5 * 1024 * 1024); // 1.5 MB per chunk
            const CONCURRENCY = 4; // 4 chunk paralel sekaligus (2-3x lebih cepat)
            const UPLOAD_URL = @json(route('admin.releases.upload-chunk'));
            const FINALIZE_URL = @json(route('admin.releases.finalize-upload'));
            const CSRF_TOKEN = @json(csrf_token());

            let isUploading = false;

            async function uploadSingleChunk(uploadId, chunkIndex, totalChunks, blob, attempt = 1) {
                const fd = new FormData();
                fd.append('_token', CSRF_TOKEN);
                fd.append('upload_id', uploadId);
                fd.append('chunk_index', String(chunkIndex));
                fd.append('total_chunks', String(totalChunks));
                fd.append('defer_assemble', '1');
                fd.append('chunk', blob, `chunk_${chunkIndex}.part`);

                try {
                    const res = await fetch(UPLOAD_URL, {
                        method: 'POST',
                        headers: { 'Accept': 'application/json' },
                        body: fd,
                        credentials: 'same-origin',
                    });
                    if (!res.ok) {
                        const errData = await res.json().catch(() => ({}));
                        throw new Error(errData.message || `HTTP ${res.status}`);
                    }
                    return await res.json();
                } catch (err) {
                    if (attempt < 3) {
                        await new Promise((r) => setTimeout(r, 800 * attempt));
                        return uploadSingleChunk(uploadId, chunkIndex, totalChunks, blob, attempt + 1);
                    }
                    throw err;
                }
            }

            async function finalizeChunkUpload(uploadId, totalChunks) {
                const fd = new FormData();
                fd.append('_token', CSRF_TOKEN);
                fd.append('upload_id', uploadId);
                fd.append('total_chunks', String(totalChunks));

                const res = await fetch(FINALIZE_URL, {
                    method: 'POST',
                    headers: { 'Accept': 'application/json' },
                    body: fd,
                    credentials: 'same-origin',
                });
                if (!res.ok) {
                    const errData = await res.json().catch(() => ({}));
                    throw new Error(errData.message || `Finalize gagal (HTTP ${res.status})`);
                }
                return await res.json();
            }

            form.addEventListener('submit', async function (e) {
                const file = fileInput.files && fileInput.files[0];
                if (!file) {
                    submitBtn.disabled = true;
                    submitBtnText.textContent = 'Menyimpan Rilis...';
                    return;
                }

                e.preventDefault();
                if (isUploading) return;

                if (!file.name.toLowerCase().endsWith('.apk')) {
                    errorBox.textContent = 'Format file tidak valid. Harap pilih file berekstensi .apk';
                    errorBox.classList.remove('hidden');
                    return;
                }

                isUploading = true;
                errorBox.classList.add('hidden');
                progressCard.classList.remove('hidden');
                spinner.classList.remove('hidden');
                submitBtn.disabled = true;
                submitBtnText.textContent = 'Mengunggah APK (4x Paralel)...';

                const totalChunks = Math.ceil(file.size / CHUNK_SIZE);
                const totalMb = (file.size / 1048576).toFixed(1);
                const uploadId = 'apk_' + Date.now() + '_' + Math.random().toString(36).slice(2, 10);
                const startTime = Date.now();
                let nextIndex = 0;
                let completedChunks = 0;
                let uploadedBytes = 0;

                statusText.textContent = `Mengunggah ${file.name} (${CONCURRENCY} jalur paralel)...`;

                try {
                    const worker = async () => {
                        while (true) {
                            const current = nextIndex++;
                            if (current >= totalChunks) break;

                            const start = current * CHUNK_SIZE;
                            const end = Math.min(file.size, start + CHUNK_SIZE);
                            const blob = file.slice(start, end);

                            await uploadSingleChunk(uploadId, current, totalChunks, blob);

                            completedChunks++;
                            uploadedBytes += (end - start);
                            const pct = Math.min(99, Math.round((uploadedBytes / file.size) * 100));
                            const uploadedMb = (uploadedBytes / 1048576).toFixed(1);
                            const elapsedSec = Math.max(0.2, (Date.now() - startTime) / 1000);
                            const speedMb = (uploadedBytes / 1048576 / elapsedSec).toFixed(2);

                            progressBar.style.width = pct + '%';
                            percentBadge.textContent = pct + '%';
                            detailText.textContent = `Chunk ${completedChunks} / ${totalChunks} • ${uploadedMb} MB / ${totalMb} MB`;
                            speedText.textContent = `${speedMb} MB/s`;
                        }
                    };

                    const workers = Array.from({ length: Math.min(CONCURRENCY, totalChunks) }, () => worker());
                    await Promise.all(workers);

                    statusText.textContent = 'Menggabungkan file APK di server...';
                    await finalizeChunkUpload(uploadId, totalChunks);

                    progressBar.style.width = '100%';
                    percentBadge.textContent = '100%';
                    spinner.classList.add('hidden');
                    statusText.textContent = '✓ APK selesai diunggah! Menyimpan metadata rilis...';
                    submitBtnText.textContent = 'Menyimpan Rilis...';

                    fileInput.value = '';
                    form.submit();
                } catch (err) {
                    isUploading = false;
                    submitBtn.disabled = false;
                    submitBtnText.textContent = 'Coba Unggah & Simpan Lagi';
                    spinner.classList.add('hidden');
                    errorBox.textContent = 'Gagal mengunggah APK: ' + (err.message || 'Koneksi terputus.');
                    errorBox.classList.remove('hidden');
                }
            });
        })();
    </script>
@endsection
