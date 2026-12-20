@extends('layouts.admin')

@section('title', 'Push Notification & Broadcast Pengumuman')

@section('breadcrumb')
    <div class="flex items-center gap-2 text-xs text-on-surface-variant">
        <a href="{{ route('admin.dashboard') }}" class="hover:text-primary transition-colors">Dashboard</a>
        <span>/</span>
        <span class="font-semibold text-primary">Push Notification & Broadcast</span>
    </div>
@endsection

@section('content')
    <div class="space-y-6">
        <!-- Header Banner -->
        <div class="flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
                <h1 class="font-headline-md text-headline-md text-primary font-bold">Push Notification & Broadcast</h1>
                <p class="font-body-sm text-body-sm text-on-surface-variant mt-1">
                    Kirim pengumuman resmi, info kajian, atau pesan syiar langsung ke perangkat mobile jamaah (Hybrid FCM v1 + Background Polling).
                </p>
            </div>
            <div class="flex items-center gap-3">
                <span class="inline-flex items-center gap-2 px-3 py-1.5 rounded-xl text-xs font-bold {{ $fcmConfigured ? 'bg-emerald-50 text-emerald-800 border border-emerald-200' : 'bg-amber-50 text-amber-800 border border-amber-200' }}">
                    <span class="w-2 h-2 rounded-full {{ $fcmConfigured ? 'bg-emerald-500' : 'bg-amber-500' }}"></span>
                    {{ $fcmConfigured ? 'FCM v1 Aktif + Polling' : 'Mode Polling Aktif (FCM Opsional)' }}
                </span>
            </div>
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

        <!-- Firebase FCM v1 Credentials Setup Card -->
        <div class="rounded-2xl p-5 border shadow-xs {{ $fcmConfigured ? 'bg-emerald-50/70 border-emerald-200' : 'bg-amber-50/80 border-amber-200' }}">
            <div class="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                <div class="space-y-1">
                    <div class="flex items-center gap-2">
                        <span class="material-symbols-outlined {{ $fcmConfigured ? 'text-emerald-700' : 'text-amber-700' }} text-[22px]">
                            {{ $fcmConfigured ? 'verified_user' : 'key' }}
                        </span>
                        <h2 class="text-sm font-bold {{ $fcmConfigured ? 'text-emerald-950' : 'text-amber-950' }}">
                            @if($fcmConfigured)
                                Firebase FCM v1 Aktif {{ $fcmProjectId ? "• Project: {$fcmProjectId}" : '' }}
                            @else
                                Aktifkan Push Instan Firebase (FCM v1)
                            @endif
                        </h2>
                    </div>
                    <p class="text-xs {{ $fcmConfigured ? 'text-emerald-800' : 'text-amber-900/80' }} max-w-2xl">
                        @if($fcmConfigured)
                            Server siap mengirim push notification secara instan (&lt; 1 detik) ke seluruh HP Android. Anda dapat mengganti file Service Account JSON kapan saja.
                        @else
                            Unduh file JSON dari <strong>Firebase Console → Project Settings → Service accounts → Generate new private key</strong>, lalu unggah di sini agar push notification terkirim instan (bukan hanya polling).
                        @endif
                    </p>
                </div>

                <form action="{{ route('admin.notifications.credentials') }}" method="POST" enctype="multipart/form-data" class="flex flex-col sm:flex-row items-stretch sm:items-center gap-2.5 shrink-0">
                    @csrf
                    <input type="file" name="firebase_credentials" accept=".json,application/json" required
                        class="text-xs bg-white border border-gray-300 rounded-xl px-3 py-2 text-on-surface max-w-xs" />
                    <button type="submit"
                        class="px-4 py-2.5 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-xs shadow-sm transition-all cursor-pointer whitespace-nowrap">
                        {{ $fcmConfigured ? 'Ganti JSON FCM' : 'Upload & Aktifkan FCM' }}
                    </button>
                </form>
            </div>
            @error('firebase_credentials')
                <p class="mt-2 text-xs font-semibold text-rose-700">{{ $message }}</p>
            @enderror
        </div>

        <!-- Stats Row -->
        <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div class="rounded-2xl bg-surface-container-lowest p-5 border border-surface-container-high shadow-xs">
                <div class="flex items-center justify-between">
                    <span class="text-xs font-bold text-on-surface-variant uppercase tracking-wider">Perangkat Terdaftar</span>
                    <span class="material-symbols-outlined text-primary">smartphone</span>
                </div>
                <p class="text-2xl font-extrabold text-primary mt-2">{{ number_format($totalDevices) }}</p>
                <p class="text-xs text-on-surface-variant mt-1">Aktif terhubung ke API Noor Mobile</p>
            </div>

            <div class="rounded-2xl bg-surface-container-lowest p-5 border border-surface-container-high shadow-xs">
                <div class="flex items-center justify-between">
                    <span class="text-xs font-bold text-on-surface-variant uppercase tracking-wider">Token FCM Aktif</span>
                    <span class="material-symbols-outlined text-secondary">bolt</span>
                </div>
                <p class="text-2xl font-extrabold text-primary mt-2">{{ number_format($fcmDevices) }}</p>
                <p class="text-xs text-on-surface-variant mt-1">Siap terima push instan via Firebase</p>
            </div>

            <div class="rounded-2xl bg-surface-container-lowest p-5 border border-surface-container-high shadow-xs">
                <div class="flex items-center justify-between">
                    <span class="text-xs font-bold text-on-surface-variant uppercase tracking-wider">Total Broadcast</span>
                    <span class="material-symbols-outlined text-emerald-600">campaign</span>
                </div>
                <p class="text-2xl font-extrabold text-primary mt-2">{{ number_format($notifications->count()) }}</p>
                <p class="text-xs text-on-surface-variant mt-1">Pengumuman & info kajian terkirim</p>
            </div>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <!-- Compose Form -->
            <div class="lg:col-span-5">
                <div class="rounded-2xl bg-surface-container-lowest p-6 border border-surface-container-high shadow-xs">
                    <h2 class="font-headline-sm text-headline-sm text-primary font-bold mb-1">Kirim Broadcast Baru</h2>
                    <p class="text-xs text-on-surface-variant mb-5">Pesan akan dikirim ke perangkat target melalui jalur FCM (jika tersedia) dan background service Noor.</p>

                    <form action="{{ route('admin.notifications.store') }}" method="POST" class="space-y-4">
                        @csrf
                        <div>
                            <label for="category" class="block text-xs font-bold text-primary mb-1">Kategori Pesan</label>
                            <select id="category" name="category" class="w-full h-10 px-3 rounded-xl bg-surface-container-low border border-surface-container-high text-sm text-on-surface focus:outline-none focus:border-primary">
                                <option value="pengumuman" {{ old('category') === 'pengumuman' ? 'selected' : '' }}>📢 Pengumuman Resmi</option>
                                <option value="kajian" {{ old('category') === 'kajian' ? 'selected' : '' }}>🕌 Info Kajian & Dakwah</option>
                                <option value="info" {{ old('category') === 'info' ? 'selected' : '' }}>✨ Informasi & Pengingat Ibadah</option>
                            </select>
                        </div>

                        <div>
                            <label for="title" class="block text-xs font-bold text-primary mb-1.5">Judul Notifikasi <span class="text-rose-500">*</span></label>
                            <input id="title" name="title" type="text" value="{{ old('title') }}" required maxlength="140"
                                placeholder="Contoh: Kajian Subuh Ahad Bersama Ustadz..."
                                class="w-full h-10 px-3.5 rounded-xl bg-surface-container-low border {{ $errors->has('title') ? 'border-rose-500 ring-1 ring-rose-500' : 'border-surface-container-high' }} text-sm text-on-surface focus:outline-none focus:border-primary" />
                            @error('title')
                                <p class="mt-1 text-[11px] font-semibold text-rose-600">{{ $message }}</p>
                            @enderror
                        </div>

                        <div>
                            <label for="body" class="block text-xs font-bold text-primary mb-1.5">Isi Pesan <span class="text-rose-500">*</span></label>
                            <textarea id="body" name="body" rows="4" required maxlength="1000"
                                placeholder="Tulis pesan singkat dan jelas untuk jamaah..."
                                class="w-full p-3.5 rounded-xl bg-surface-container-low border {{ $errors->has('body') ? 'border-rose-500 ring-1 ring-rose-500' : 'border-surface-container-high' }} text-sm text-on-surface focus:outline-none focus:border-primary">{{ old('body') }}</textarea>
                            @error('body')
                                <p class="mt-1 text-[11px] font-semibold text-rose-600">{{ $message }}</p>
                            @enderror
                        </div>

                        <div>
                            <label for="target_type" class="block text-xs font-bold text-primary mb-1">Target Penerima</label>
                            <select id="target_type" name="target_type" onchange="toggleTargetValueField()"
                                class="w-full h-10 px-3 rounded-xl bg-surface-container-low border border-surface-container-high text-sm text-on-surface focus:outline-none focus:border-primary">
                                <option value="all" {{ old('target_type', 'all') === 'all' ? 'selected' : '' }}>Semua Pengguna</option>
                                <option value="role" {{ old('target_type') === 'role' ? 'selected' : '' }}>Berdasarkan Peran (Jamaah / Ustadz)</option>
                                <option value="city" {{ old('target_type') === 'city' ? 'selected' : '' }}>Berdasarkan Wilayah / Kota</option>
                            </select>
                        </div>

                        <div id="targetRoleWrapper" class="hidden">
                            <label for="target_role_select" class="block text-xs font-bold text-primary mb-1">Pilih Peran</label>
                            <select id="target_role_select" class="w-full h-10 px-3 rounded-xl bg-surface-container-low border border-surface-container-high text-sm text-on-surface">
                                <option value="jamaah">Jamaah</option>
                                <option value="ustadz">Ustadz</option>
                            </select>
                        </div>

                        <div id="targetCityWrapper" class="hidden">
                            <label for="target_city_input" class="block text-xs font-bold text-primary mb-1">Nama Kota / Kabupaten</label>
                            <input id="target_city_input" type="text" list="knownCitiesList"
                                placeholder="Contoh: Bogor, Jakarta, Bandung..."
                                class="w-full h-10 px-3 rounded-xl bg-surface-container-low border border-surface-container-high text-sm text-on-surface" />
                            <datalist id="knownCitiesList">
                                @foreach($knownCities as $city)
                                    <option value="{{ $city }}"></option>
                                @endforeach
                                <option value="Jakarta"></option>
                                <option value="Bogor"></option>
                                <option value="Bandung"></option>
                                <option value="Surabaya"></option>
                            </datalist>
                        </div>

                        <input type="hidden" id="target_value" name="target_value" value="{{ old('target_value') }}" />

                        <button type="submit"
                            class="w-full h-11 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm shadow-md transition-all flex items-center justify-center gap-2 cursor-pointer">
                            <span class="material-symbols-outlined text-[18px]">send</span>
                            <span>Kirim Push Notification Sekarang</span>
                        </button>
                    </form>
                </div>
            </div>

            <!-- Broadcast History -->
            <div class="lg:col-span-7">
                <div class="rounded-2xl bg-surface-container-lowest p-6 border border-surface-container-high shadow-xs">
                    <h2 class="font-headline-sm text-headline-sm text-primary font-bold mb-4">Riwayat Broadcast Terkirim</h2>

                    @if($notifications->isEmpty())
                        <div class="text-center py-12 text-on-surface-variant text-sm">
                            <span class="material-symbols-outlined text-4xl text-outline mb-2 block">notifications_none</span>
                            Belum ada push notification yang dikirim.
                        </div>
                    @else
                        <div class="space-y-3">
                            @foreach($notifications as $item)
                                <div class="p-4 rounded-xl bg-surface-container-low border border-surface-container-high flex items-start justify-between gap-4">
                                    <div class="space-y-1 flex-1">
                                        <div class="flex items-center gap-2 flex-wrap">
                                            <span class="px-2 py-0.5 rounded-md text-[10px] font-bold uppercase {{ $item->category === 'kajian' ? 'bg-amber-100 text-amber-800' : ($item->category === 'pengumuman' ? 'bg-emerald-100 text-emerald-800' : 'bg-sky-100 text-sky-800') }}">
                                                {{ $item->category }}
                                            </span>
                                            <span class="px-2 py-0.5 rounded-md text-[10px] font-semibold bg-surface-container-high text-on-surface-variant">
                                                @if($item->target_type === 'all')
                                                    Semua Pengguna
                                                @elseif($item->target_type === 'role')
                                                    Peran: {{ ucfirst((string) $item->target_value) }}
                                                @else
                                                    Kota: {{ $item->target_value }}
                                                @endif
                                            </span>
                                            <span class="text-[11px] text-outline">
                                                {{ $item->sent_at ? $item->sent_at->format('d M Y, H:i') : '-' }}
                                            </span>
                                        </div>
                                        <h3 class="text-sm font-bold text-primary">{{ $item->title }}</h3>
                                        <p class="text-xs text-on-surface-variant leading-relaxed">{{ $item->body }}</p>
                                        <div class="text-[11px] text-outline pt-1">
                                            Mode: <strong class="text-primary">{{ strtoupper($item->delivery_mode) }}</strong>
                                            @if($item->fcm_sent_count > 0)
                                                • FCM Terkirim: {{ $item->fcm_sent_count }}
                                            @endif
                                        </div>
                                    </div>
                                    <form action="{{ route('admin.notifications.destroy', $item->id) }}" method="POST" onsubmit="return confirm('Hapus riwayat notifikasi ini?')">
                                        @csrf
                                        @method('DELETE')
                                        <button type="submit" class="p-1.5 rounded-lg text-rose-600 hover:bg-rose-50 transition-colors cursor-pointer" title="Hapus">
                                            <span class="material-symbols-outlined text-[18px]">delete</span>
                                        </button>
                                    </form>
                                </div>
                            @endforeach
                        </div>
                    @endif
                </div>
            </div>
        </div>
    </div>

    <script>
        function syncTargetValue() {
            const type = document.getElementById('target_type').value;
            const hidden = document.getElementById('target_value');
            if (type === 'role') {
                hidden.value = document.getElementById('target_role_select').value;
            } else if (type === 'city') {
                hidden.value = document.getElementById('target_city_input').value;
            } else {
                hidden.value = '';
            }
        }

        function toggleTargetValueField() {
            const type = document.getElementById('target_type').value;
            document.getElementById('targetRoleWrapper').classList.toggle('hidden', type !== 'role');
            document.getElementById('targetCityWrapper').classList.toggle('hidden', type !== 'city');
            syncTargetValue();
        }

        document.getElementById('target_role_select').addEventListener('change', syncTargetValue);
        document.getElementById('target_city_input').addEventListener('input', syncTargetValue);
        toggleTargetValueField();
    </script>
@endsection
