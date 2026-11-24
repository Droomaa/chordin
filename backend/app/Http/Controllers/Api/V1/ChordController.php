<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Http\Controllers\Controller;
use App\Http\Requests\Api\V1\ListChordsRequest;
use App\Http\Resources\ChordResource;
use App\Models\Chord;
use Illuminate\Http\Resources\Json\AnonymousResourceCollection;

final class ChordController extends Controller
{
    public function index(ListChordsRequest $request): AnonymousResourceCollection
    {
        $chords = Chord::query()
            ->when($request->difficulty(), fn ($query, string $difficulty) => $query->where('difficulty', $difficulty))
            ->orderBy('id')
            ->get();

        return ChordResource::collection($chords);
    }

    public function show(Chord $chord): ChordResource
    {
        return new ChordResource($chord);
    }
}
