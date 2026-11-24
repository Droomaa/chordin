# Patch `backend/app/Models/User.php`

Tambahkan tiga hal pada User bawaan Laravel (jangan timpa seluruh file):

```php
use Laravel\Sanctum\HasApiTokens;          // 1. import

class User extends Authenticatable
{
    use HasApiTokens, HasFactory, Notifiable; // 2. tambah HasApiTokens

    /** Default level model agar $user->is_premium === false tepat setelah create(). */
    protected $attributes = ['is_premium' => false];   // 3. properti baru

    // is_premium & premium_activated_at SENGAJA tidak masuk $fillable.

    protected function casts(): array
    {
        return [
            'email_verified_at' => 'datetime',
            'password' => 'hashed',
            'is_premium' => 'boolean',                 // 4. tambah dua cast
            'premium_activated_at' => 'datetime',
        ];
    }
}
```
