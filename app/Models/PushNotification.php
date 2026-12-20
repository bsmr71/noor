<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Builder;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class PushNotification extends Model
{
    protected $fillable = [
        'title',
        'body',
        'category',
        'target_type',
        'target_value',
        'delivery_mode',
        'fcm_sent_count',
        'fcm_failed_count',
        'created_by',
        'sent_at',
    ];

    /**
     * @return array<string, string>
     */
    protected function casts(): array
    {
        return [
            'sent_at' => 'datetime',
        ];
    }

    public function creator(): BelongsTo
    {
        return $this->belongsTo(User::class, 'created_by');
    }

    /**
     * Filter notifications applicable to a specific role and city.
     */
    public function scopeForAudience(Builder $query, ?string $role = null, ?string $city = null): Builder
    {
        return $query->where(function (Builder $q) use ($role, $city): void {
            $q->where('target_type', 'all');

            if ($role !== null && $role !== '') {
                $q->orWhere(function (Builder $roleQuery) use ($role): void {
                    $roleQuery->where('target_type', 'role')
                        ->whereRaw('LOWER(target_value) = ?', [strtolower($role)]);
                });
            }

            if ($city !== null && $city !== '') {
                $q->orWhere(function (Builder $cityQuery) use ($city): void {
                    $cityQuery->where('target_type', 'city')
                        ->whereRaw('INSTR(LOWER(?), LOWER(target_value)) > 0', [$city]);
                });
            }
        });
    }
}
