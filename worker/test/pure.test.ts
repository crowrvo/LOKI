import { describe, expect, it } from "vitest";
import { ID, newId, remaining } from "../src/images";
import { open, pick, seal } from "../src/pack";
import { slim, UUID } from "../src/profiles";

describe("images", () => {
	it("makes ids the LOKI marker accepts", () => {
		const marker = /\[img:([a-z0-9]{1,3}\/[A-Za-z0-9_-]{4,32})\]/;
		for (let i = 0; i < 50; i++) {
			const id = newId();
			expect(id).toMatch(ID);
			expect(`[img:${id}]`.match(marker)?.[1]).toBe(id);
		}
	});

	it("counts the seconds left", () => {
		const now = Date.UTC(2026, 11, 8, 12, 0);
		expect(remaining(now + 90_500, now)).toBe(90);
		expect(remaining(now - 1, now)).toBe(0);
	});
});

describe("profiles", () => {
	it("keeps only the asked member", () => {
		const uuid = "0123456789abcdef0123456789abcdef";
		expect(uuid).toMatch(UUID);
		const out = slim(uuid, {
			profiles: [{ profile_id: "p1", cute_name: "Peach", game_mode: "ironman", selected: true, banking: { balance: 5 }, members: { [uuid]: { currencies: { coin_purse: 3 }, quests: { x: 1 } }, other: { b: 2 } } }],
		}, 7);
		expect(out).toEqual({
			uuid,
			fetchedAt: 7,
			profiles: [{ id: "p1", name: "Peach", mode: "ironman", selected: true, bank: 5, members: [uuid, "other"], member: { currencies: { coin_purse: 3 } } }],
		});
		expect(slim(uuid, { profiles: null }, 1).profiles).toEqual([]);
	});
});

describe("pack", () => {
	it("keeps only what the viewer reads", () => {
		expect(pick({ inventory: { inv_contents: { data: "x" }, backpack_icons: { 0: 1 } }, dungeons: { treasures: [1], secrets: 9 }, objectives: {} }))
			.toEqual({ inventory: { inv_contents: { data: "x" } }, dungeons: { secrets: 9 } });
		expect(pick(undefined)).toBeNull();
	});

	it("seals and opens", async () => {
		const key = btoa(String.fromCharCode(...crypto.getRandomValues(new Uint8Array(32))));
		const json = JSON.stringify({ a: "b".repeat(500) });
		const box = await seal(json, key);
		expect(box[0]).toBe(1);
		expect(box.length).toBeLessThan(json.length);
		expect(await open(box, key)).toBe(json);
		const other = btoa(String.fromCharCode(...new Uint8Array(32)));
		await expect(open(box, other)).rejects.toThrow();
	});
});
