<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Http\Controllers\Controller;
use App\Http\Requests\Api\V1\SaveChordOverrideRequest;
use App\Http\Resources\ResolvedChordResource;
use App\Models\Chord;
use App\Models\Song;
use App\Services\Songs\ChordOverrideService;
use Illuminate\Http\Request;
use Illuminate\Http\Response;

/** Ngulik chord (PRD F8). `{chord}` selalu slug chord asli, bukan chord yang sedang tampil. */
final class ChordOverrideController extends Controller
{
    public function __construct(private readonly ChordOverrideService $overrides) {}

    public function update(SaveChordOverrideRequest $request, Song $song, Chord $chord): ResolvedChordResource
    {
        return new ResolvedChordResource(
            $this->overrides->save($request->user(), $song, $chord, $request->replacement()),
        );
    }

    public function destroy(Request $request, Song $song, Chord $chord): Response
    {
        $this->overrides->reset($request->user(), $song, $chord);

        return response()->noContent();
    }

    public function destroyAll(Request $request, Song $song): Response
    {
        $this->overrides->resetAll($request->user(), $song);

        return response()->noContent();
    }
}
