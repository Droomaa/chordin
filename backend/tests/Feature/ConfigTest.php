<?php

declare(strict_types=1);

it('sets sanctum token expiry to 30 days', function () {
    expect(config('sanctum.expiration'))->toBe(43200);
});

it('keeps mock subscription off by default', function () {
    expect(config('chordin.mock_subscription'))->toBeFalse();
});
