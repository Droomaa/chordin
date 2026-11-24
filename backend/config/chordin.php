<?php

declare(strict_types=1);

return [
    /*
    | Mengaktifkan POST /api/v1/subscription/mock-upgrade dan /mock-downgrade.
    | Hanya untuk MVP lokal; wajib false di lingkungan lain.
    */
    'mock_subscription' => (bool) env('MOCK_SUBSCRIPTION', false),
];
