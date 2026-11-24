<?php

declare(strict_types=1);

use App\Rules\ValidChordData;
use Database\Seeders\Data\ChordCatalog;

/** @return list<string> */
function chordDataErrors(mixed $data): array
{
    $messages = [];
    (new ValidChordData)->validate('chord_data', $data, function (string $message) use (&$messages): void {
        $messages[] = $message;
    });

    return $messages;
}

function cMajor(): array
{
    return ChordCatalog::build('x32010', [5 => 3, 4 => 2, 2 => 1]);
}

it('accepts c major', function () {
    expect(chordDataErrors(cMajor()))->toBe([]);
});

it('accepts a barre chord where the barre finger repeats', function () {
    $f = ChordCatalog::build('133211', [6 => 1, 5 => 4, 4 => 3, 3 => 2, 2 => 1, 1 => 1], [
        'fret' => 1, 'from_string' => 6, 'to_string' => 1, 'finger_id' => 1,
    ]);

    expect(chordDataErrors($f))->toBe([]);
});

it('rejects a non array value', function () {
    expect(chordDataErrors('x32010'))->not->toBe([]);
});

it('rejects duplicate string numbers', function () {
    $data = cMajor();
    $data['strings'][1]['string'] = 6;

    expect(chordDataErrors($data))->toContain('string 6 is duplicated.');
});

it('rejects a chord that does not have six strings', function () {
    $data = cMajor();
    array_pop($data['strings']);

    expect(chordDataErrors($data))->toContain('strings must contain exactly 6 entries.');
});

it('rejects fret 0 and fret 6 on a fretted string', function (int $fret) {
    $data = cMajor();
    $data['strings'][1]['fret'] = $fret;

    expect(chordDataErrors($data))->toContain('string 5: fret must be an integer 1-5.');
})->with([0, 6]);

it('rejects finger_id 5', function () {
    $data = cMajor();
    $data['strings'][1]['finger_id'] = 5;

    expect(chordDataErrors($data))->toContain('string 5: finger_id must be an integer 1-4.');
});

it('rejects a finger used twice without a barre', function () {
    $data = cMajor();
    $data['strings'][2]['finger_id'] = 3;

    expect(chordDataErrors($data))->toContain('finger_id 3 is used more than once.');
});

it('rejects a repeated finger that does not match the barre fret', function () {
    $data = ChordCatalog::build('133211', [6 => 1, 5 => 4, 4 => 3, 3 => 2, 2 => 1, 1 => 1], [
        'fret' => 2, 'from_string' => 6, 'to_string' => 1, 'finger_id' => 1,
    ]);

    expect(chordDataErrors($data))->toContain('finger_id 1 is used more than once.');
});

it('rejects a barre with missing fields', function () {
    $data = cMajor();
    $data['barre'] = ['fret' => 1, 'finger_id' => 1];

    expect(chordDataErrors($data))->not->toBe([]);
});
