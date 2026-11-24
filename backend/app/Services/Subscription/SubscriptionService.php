<?php

declare(strict_types=1);

namespace App\Services\Subscription;

use App\Models\User;
use Illuminate\Support\Facades\Log;

/**
 * Subscription mock untuk MVP: mengubah status premium tanpa pembayaran.
 * `is_premium` tidak mass-assignable, jadi perubahan lewat forceFill di sini saja.
 */
final class SubscriptionService
{
    public function mockUpgrade(User $user): User
    {
        $user->forceFill(['is_premium' => true, 'premium_activated_at' => now()])->save();

        Log::info('Mock subscription upgraded.', ['user_id' => $user->id]);

        return $user;
    }

    public function mockDowngrade(User $user): User
    {
        $user->forceFill(['is_premium' => false, 'premium_activated_at' => null])->save();

        Log::info('Mock subscription downgraded.', ['user_id' => $user->id]);

        return $user;
    }
}
