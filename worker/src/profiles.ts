import type { Env } from "./index";
import { pick, seal } from "./pack";

export const UUID = /^[0-9a-f]{32}$/;

type HypixelProfile = {
	profile_id: string;
	cute_name?: string;
	game_mode?: string;
	selected?: boolean;
	banking?: { balance?: number };
	members?: Record<string, unknown>;
};

export type Slim = {
	uuid: string;
	fetchedAt: number;
	profiles: Array<{
		id: string;
		name: string;
		mode: string;
		selected: boolean;
		bank: number | null;
		members: string[];
		member: unknown;
	}>;
};

export function slim(uuid: string, raw: { profiles?: HypixelProfile[] | null }, now: number): Slim {
	return {
		uuid,
		fetchedAt: now,
		profiles: (raw.profiles ?? []).map((p) => ({
			id: p.profile_id,
			name: p.cute_name ?? "",
			mode: p.game_mode ?? "normal",
			selected: p.selected ?? false,
			bank: p.banking?.balance ?? null,
			members: Object.keys(p.members ?? {}),
			member: pick(p.members?.[uuid]),
		})),
	};
}

function cacheKey(uuid: string): Request {
	return new Request(`https://cache.loki/pv4/${uuid}`);
}

async function reply(body: string, fetchedAt: number, stale: boolean, env: Env): Promise<Response> {
	return new Response(await seal(body, env.PV_KEY), {
		headers: {
			"Content-Type": "application/octet-stream",
			"Cache-Control": "private, max-age=300",
			"X-Fetched-At": String(fetchedAt),
			"X-Stale": stale ? "1" : "0",
		},
	});
}

export async function profiles(uuid: string, env: Env, ctx: ExecutionContext): Promise<Response> {
	const cache = caches.default;
	const cached = await cache.match(cacheKey(uuid));
	const cachedAt = Number(cached?.headers.get("X-Fetched-At") ?? 0);
	const fresh = Date.now() - cachedAt < Number(env.PROFILE_FRESH_MINUTES) * 60_000;
	if (cached && fresh) return reply(await cached.text(), cachedAt, false, env);

	let upstream: Response;
	try {
		upstream = await fetch(`https://api.hypixel.net/v2/skyblock/profiles?uuid=${uuid}`, { headers: { "API-Key": env.HYPIXEL_KEY } });
	} catch {
		return cached ? reply(await cached.text(), cachedAt, true, env) : new Response("hypixel unreachable", { status: 502 });
	}
	if (!upstream.ok) {
		if (cached) return reply(await cached.text(), cachedAt, true, env);
		return new Response(upstream.status === 429 ? "busy, try later" : "hypixel error", { status: upstream.status === 429 ? 429 : 502 });
	}

	const now = Date.now();
	const body = JSON.stringify(slim(uuid, await upstream.json(), now));
	const stored = new Response(body, {
		headers: { "Content-Type": "application/json", "Cache-Control": `public, max-age=${Number(env.PROFILE_STALE_HOURS) * 3600}`, "X-Fetched-At": String(now) },
	});
	ctx.waitUntil(cache.put(cacheKey(uuid), stored));
	return reply(body, now, false, env);
}
