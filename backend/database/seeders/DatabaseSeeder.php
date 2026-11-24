<?php

declare(strict_types=1);

namespace Database\Seeders;

use App\Models\User;
use Illuminate\Database\Seeder;

class DatabaseSeeder extends Seeder
{
    public function run(): void
    {
        $this->call([
            ChordSeeder::class,
            SongSeeder::class,
        ]);

        // Akun demo hanya di lingkungan lokal, untuk Postman dan uji manual.
        if (app()->environment('local')) {
            User::updateOrCreate(
                ['email' => 'demo@chordin.test'],
                ['name' => 'Demo Free', 'password' => 'password123'],
            );

            User::updateOrCreate(
                ['email' => 'premium@chordin.test'],
                ['name' => 'Demo Premium', 'password' => 'password123'],
            )->forceFill(['is_premium' => true, 'premium_activated_at' => now()])->save();
        }
    }
}
