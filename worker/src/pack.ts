const MEMBER: Record<string, true | string[]> = {
	player_data: true,
	profile: true,
	currencies: true,
	leveling: ["experience"],
	fairy_soul: ["total_collected"],
	dungeons: ["dungeon_types", "player_classes", "selected_dungeon_class", "secrets"],
	slayer: ["slayer_bosses"],
	inventory: ["inv_contents", "ender_chest_contents", "backpack_contents", "personal_vault_contents", "bag_contents",
		"wardrobe_contents", "equipment_contents", "inv_armor", "sacks_counts"],
	pets_data: ["pets"],
	accessory_bag_storage: true,
	mining_core: true,
	foraging_core: true,
	skill_tree: true,
	garden_player_data: ["copper"],
	nether_island_player_data: true,
	trophy_fish: ["total_caught"],
	collection: true,
	bestiary: ["kills"],
	rift: ["enigma", "dead_cats", "gallery", "castle"],
};

export function pick(member: unknown): unknown {
	if (!member || typeof member !== "object") return member ?? null;
	const src = member as Record<string, unknown>;
	const out: Record<string, unknown> = {};
	for (const [key, keep] of Object.entries(MEMBER)) {
		const value = src[key];
		if (value === undefined) continue;
		if (keep === true || !value || typeof value !== "object") {
			out[key] = value;
			continue;
		}
		const part: Record<string, unknown> = {};
		for (const sub of keep) if ((value as Record<string, unknown>)[sub] !== undefined) part[sub] = (value as Record<string, unknown>)[sub];
		out[key] = part;
	}
	return out;
}

export const VERSION = 1;

async function key(base64: string): Promise<CryptoKey> {
	const raw = Uint8Array.from(atob(base64.replace(/[^A-Za-z0-9+/=]/g, "")), (c) => c.charCodeAt(0));
	return crypto.subtle.importKey("raw", raw, "AES-GCM", false, ["encrypt", "decrypt"]);
}

async function pipe(data: Uint8Array, stream: CompressionStream | DecompressionStream): Promise<Uint8Array> {
	return new Uint8Array(await new Response(new Blob([data]).stream().pipeThrough(stream)).arrayBuffer());
}

export async function seal(json: string, base64Key: string): Promise<Uint8Array> {
	const packed = await pipe(new TextEncoder().encode(json), new CompressionStream("deflate-raw"));
	const iv = crypto.getRandomValues(new Uint8Array(12));
	const sealed = new Uint8Array(await crypto.subtle.encrypt({ name: "AES-GCM", iv }, await key(base64Key), packed));
	const out = new Uint8Array(1 + iv.length + sealed.length);
	out[0] = VERSION;
	out.set(iv, 1);
	out.set(sealed, 1 + iv.length);
	return out;
}

export async function open(box: Uint8Array, base64Key: string): Promise<string> {
	if (box[0] !== VERSION) throw new Error("unknown version");
	const plain = await crypto.subtle.decrypt({ name: "AES-GCM", iv: box.slice(1, 13) }, await key(base64Key), box.slice(13));
	return new TextDecoder().decode(await pipe(new Uint8Array(plain), new DecompressionStream("deflate-raw")));
}
