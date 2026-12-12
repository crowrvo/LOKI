import { ID, serve, upload } from "./images";
import { profiles, UUID } from "./profiles";

export interface Env {
	IMAGES: KVNamespace;
	HYPIXEL_KEY: string;
	UPLOAD_TOKEN: string;
	PUBLIC_URL: string;
	IMAGE_TTL_MINUTES: string;
	PROFILE_FRESH_MINUTES: string;
	PROFILE_STALE_HOURS: string;
	PV_KEY: string;
}

export default {
	async fetch(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
		const path = new URL(request.url).pathname.slice(1);
		if (request.method === "POST" && path === "i") return upload(request, env);
		if (request.method !== "GET") return new Response("method not allowed", { status: 405 });
		const image = path.endsWith(".png") ? path.slice(0, -4) : null;
		if (image && ID.test(image)) return serve(request, image, env, ctx);
		if (path.startsWith("pv/") && (request.headers.get("User-Agent") ?? "").startsWith("LOKI/")) {
			const uuid = path.slice(3).replaceAll("-", "").toLowerCase();
			if (UUID.test(uuid)) return profiles(uuid, env, ctx);
		}
		return new Response("not found", { status: 404 });
	},
} satisfies ExportedHandler<Env>;
