import type { Env } from "./index";

const MAX_BYTES = 4 * 1024 * 1024;
const TYPES = new Set(["image/png", "image/jpeg", "image/gif"]);
const ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
export const ID = /^i\/[A-Za-z0-9]{10}$/;

interface Meta {
	type: string;
	expires: number;
}

export function newId(): string {
	const bytes = crypto.getRandomValues(new Uint8Array(10));
	return "i/" + Array.from(bytes, (b) => ALPHABET[b % ALPHABET.length]).join("");
}

export function remaining(expires: number, now: number): number {
	return Math.max(0, Math.floor((expires - now) / 1000));
}

function authorized(request: Request, token: string): boolean {
	const given = new TextEncoder().encode(request.headers.get("Authorization") ?? "");
	const wanted = new TextEncoder().encode(`Bearer ${token}`);
	return given.byteLength === wanted.byteLength && crypto.subtle.timingSafeEqual(given, wanted);
}

export async function upload(request: Request, env: Env): Promise<Response> {
	if (!env.UPLOAD_TOKEN || !authorized(request, env.UPLOAD_TOKEN)) return new Response("unauthorized", { status: 401 });
	const type = (request.headers.get("Content-Type") ?? "").split(";")[0].trim();
	if (!TYPES.has(type)) return new Response("png, jpeg or gif only", { status: 415 });
	const length = Number(request.headers.get("Content-Length") ?? NaN);
	if (!(length > 0) || length > MAX_BYTES) return new Response("too large", { status: 413 });
	const body = await request.arrayBuffer();
	if (body.byteLength > MAX_BYTES) return new Response("too large", { status: 413 });
	const id = newId();
	const ttl = Number(env.IMAGE_TTL_MINUTES) * 60;
	await env.IMAGES.put(id, body, { expirationTtl: ttl, metadata: { type, expires: Date.now() + ttl * 1000 } satisfies Meta });
	return Response.json({ id, url: `${env.PUBLIC_URL}/${id}.png` }, { status: 201 });
}

export async function serve(request: Request, id: string, env: Env, ctx: ExecutionContext): Promise<Response> {
	const cache = caches.default;
	const hit = await cache.match(request);
	if (hit) return hit;
	const { value, metadata } = await env.IMAGES.getWithMetadata<Meta>(id, "arrayBuffer");
	const left = metadata ? remaining(metadata.expires, Date.now()) : 0;
	if (!value || !metadata || left === 0) return new Response("gone", { status: 404 });
	const response = new Response(value, {
		headers: {
			"Content-Type": metadata.type,
			"Cache-Control": `public, max-age=${left}`,
			"X-Content-Type-Options": "nosniff",
		},
	});
	ctx.waitUntil(cache.put(request, response.clone()));
	return response;
}
