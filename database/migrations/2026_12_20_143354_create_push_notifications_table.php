<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('push_notifications', function (Blueprint $table) {
            $table->id();
            $table->string('title');
            $table->text('body');
            $table->string('category', 40)->default('pengumuman')->index(); // pengumuman, kajian, adzan, info
            $table->string('target_type', 30)->default('all')->index(); // all, role, city
            $table->string('target_value', 100)->nullable()->index(); // jamaah, ustadz, Bogor, Jakarta, etc.
            $table->string('delivery_mode', 30)->default('hybrid'); // fcm, polling, hybrid
            $table->unsignedInteger('fcm_sent_count')->default(0);
            $table->unsignedInteger('fcm_failed_count')->default(0);
            $table->foreignId('created_by')->nullable()->constrained('users')->nullOnDelete();
            $table->timestamp('sent_at')->nullable()->index();
            $table->timestamps();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('push_notifications');
    }
};
