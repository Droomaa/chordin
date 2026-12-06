<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Http\Controllers\Controller;
use App\Http\Requests\Api\V1\ListSongsRequest;
use App\Http\Resources\SongCollection;
use App\Http\Resources\SongDetailResource;
use App\Models\Song;
use App\Services\Songs\SongService;
use Illuminate\Http\Request;

final class SongController extends Controller
{
    public function __construct(private readonly SongService $songs) {}

    public function index(ListSongsRequest $request): SongCollection
    {
        return new SongCollection($this->songs->paginate($request->perPage()));
    }

    public function show(Request $request, Song $song): SongDetailResource
    {
        $user = $request->user();

        return new SongDetailResource($this->songs->detailFor($song, $user), $this->songs->overridesFor($song, $user));
    }
}
