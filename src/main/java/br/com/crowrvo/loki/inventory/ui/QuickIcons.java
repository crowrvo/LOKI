package br.com.crowrvo.loki.inventory.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Map;

final class QuickIcons {
	private static final String KEYS = "dglwfrymvckabehs";
	private static final int[] FULL = {0xFF7A5A1A, 0xFFC99A2E, 0xFFE8C060, 0xFFFFF1C2, 0xFFFF7A2A, 0xFFB3260E, 0xFFFFB347, 0xFFB57BFF, 0xFF6A3DFF, 0xFF5FE3FF, 0xFF2A1E14, 0xFF8A5A3A, 0xFFB07A4A, 0xFF5A3A22, 0xFF3A2414, 0xFFD9A066};
	private static final int[] MUTED = {0xFF5A4214, 0xFF8A6A24, 0xFFA8843A, 0xFFC9A85A, 0xFFA8843A, 0xFF7A5A1A, 0xFFC9A85A, 0xFFA8843A, 0xFF8A6A24, 0xFFC9A85A, 0xFF2A1E14, 0xFF6A4A2A, 0xFF7A5A34, 0xFF4A3220, 0xFF33241A, 0xFF8A6A40};
	private static final Map<QuickAccess.Button, String[]> ICONS = Map.ofEntries(
			Map.entry(QuickAccess.Button.STORAGE, new String[]{
					"............",
					".dggggggggd.",
					"dlllllllllld",
					"dgggggggggg ",
					"dddddwwdddd.",
					"dggggwfggggd",
					"dggggddggggd",
					"dggggggggggd",
					"dggggggggggd",
					"ddddddddddd.",
					"............",
					"............"}),
			Map.entry(QuickAccess.Button.SACKS, new String[]{
					"....ffff....",
					".....dd.....",
					"....gddg....",
					"...gllllg...",
					"..gllwllgg..",
					".gllwlllggg.",
					".glllllgggg.",
					".gllllggggg.",
					".ggllgggggd.",
					"..dggggggd..",
					"...dddddd...",
					"............"}),
			Map.entry(QuickAccess.Button.FAST_TRAVEL, new String[]{
					"....dggd....",
					"..dg....gd..",
					".g..mmmm..g.",
					".g.m.vv.m.g.",
					"d.m.v..v.m.d",
					"g.m.v.cv.m.g",
					"g.m.vc.v.m.g",
					"d.m.v..v.m.d",
					".g.m.vv.m.g.",
					".g..mmmm..g.",
					"..dg....gd..",
					"....dggd...."}),
			Map.entry(QuickAccess.Button.AUCTION_HOUSE, new String[]{
					"............",
					".ddlllllldd.",
					".dlwwwwwwld.",
					".ddlllllldd.",
					".....ff.....",
					".....gg.....",
					".....gg.....",
					".....gg.....",
					".....dd.....",
					"..dllllllld.",
					".dggggggggd.",
					"............"}),
			Map.entry(QuickAccess.Button.BAZAAR, new String[]{
					".....ww.....",
					"lllllllllll.",
					".g...gg...g.",
					".g...gg...g.",
					"g.g..gg..g.g",
					"ffff.gg.ffff",
					"rrrr.gg.rrrr",
					".....gg.....",
					".....gg.....",
					"...dllllld..",
					"..dddddddd..",
					"............"}),
			Map.entry(QuickAccess.Button.PETS, new String[]{
					"............",
					"..ll....ll..",
					".lwgl..lwgl.",
					".lggl..lggl.",
					"..gg....gg..",
					"ll........ll",
					"lgl.ffff.lgl",
					".g.fyyyyf.g.",
					"...fyyyyyf..",
					"...fyyyyyf..",
					"....frrrf...",
					"............"}),
			Map.entry(QuickAccess.Button.LOADOUTS, new String[]{
					"l..........l",
					"wl........lw",
					".wl......lw.",
					"..wl....lw..",
					"...wl..lw...",
					"....wllw....",
					"....lwwl....",
					"...lw..wl...",
					"..fd....df..",
					".fdf....fdf.",
					"ff........ff",
					"f..........f"}),
			Map.entry(QuickAccess.Button.WARDROBE, new String[]{
					"............",
					"..gg....gg..",
					".glldwwdllg.",
					"glllwllwlllg",
					"gllllwwllllg",
					"dgllllllllgd",
					".dgllfflllg.",
					".dgllrfllgd.",
					"..glllllllg.",
					"..gllllllld.",
					"..dddddddd..",
					"............"}),
			Map.entry(QuickAccess.Button.ACCESSORY_BAG, new String[]{
					"...dg..gd...",
					"..d......d..",
					".d........d.",
					".g........g.",
					"..g......g..",
					"...g....g...",
					"....gllg....",
					"...lmmmml...",
					"..lmvwmmvl..",
					"..lmvmmmvl..",
					"...lmvvml...",
					"....llll...."}),
			Map.entry(QuickAccess.Button.TRADES, new String[]{
					"............",
					".....l......",
					"....lw......",
					"...lwwwwwww.",
					"....lw......",
					".....l......",
					"......f.....",
					"......yf....",
					".fffffyyf...",
					"......yf....",
					"......f.....",
					"............"}),
			Map.entry(QuickAccess.Button.CRAFTING, new String[]{
					"............",
					".gllllllllg.",
					"gsbbebbebbsg",
					"gbaaeaaeaabg",
					"geeeeeeeeeeg",
					"gbaaeaaeaabg",
					"geeeeeeeeeeg",
					"gbaaeaaeaabg",
					"dhhhhhhhhhhd",
					"dbalabbfabad",
					"daelaaefaead",
					"dhhhhhhhhhhd"}),
			Map.entry(QuickAccess.Button.QUIVER, new String[]{
					"..w..w..w...",
					".wlw.wlwwlw.",
					"..g..g..g...",
					"..g..g..g...",
					".dggggggggd.",
					".dlllllllld.",
					".dgggggggfd.",
					".dlllllllld.",
					".dgggggggfd.",
					".dlllllllld.",
					"..dddddddd..",
					"............"}),
			Map.entry(QuickAccess.Button.COLLECTIONS, new String[]{
					"............",
					".dgggg.gggd.",
					"dllllldlllld",
					"dllw.ldl.lld",
					"dll..ldl.lld",
					"dllllldllmld",
					"dll..ldlmvld",
					"dllllldllmld",
					"dgggggdggggd",
					".ddddd.dddd.",
					"............",
					"............"}),
			Map.entry(QuickAccess.Button.SKILLS, new String[]{
					".....ff.....",
					".....yy.....",
					"....fwwf....",
					"..ffywwyff..",
					"...fywwyf...",
					"....yffy....",
					"...fy..yf...",
					"...f....f...",
					".....gg.....",
					"...dllllld..",
					"....dddd....",
					"............"}),
			Map.entry(QuickAccess.Button.CALENDAR, new String[]{
					"..w......w..",
					".dlddddddld.",
					".dllllllllld",
					".dggggggggd.",
					".dlwlwlwlwd.",
					".dllllllld..",
					".dlwlflwlwd.",
					".dllllllld..",
					".dlwlwlwlwd.",
					".dllllllld..",
					".dddddddddd.",
					"............"}),
			Map.entry(QuickAccess.Button.SETTINGS, new String[]{
					".....gg.....",
					"..g.gllg.g..",
					".glglllglgl.",
					"..lll..lll..",
					".gll.ff.llg.",
					"glll.fy.lllg",
					"glll.yf.lllg",
					".gll.ff.llg.",
					"..lll..lll..",
					".glglllglgl.",
					"..g.gllg.g..",
					".....gg....."}));

	static boolean has(QuickAccess.Button button) {
		return ICONS.containsKey(button);
	}

	static void draw(GuiGraphicsExtractor g, QuickAccess.Button button, int x, int y, boolean lit) {
		String[] rows = ICONS.get(button);
		int[] pal = lit ? FULL : MUTED;
		for (int r = 0; r < rows.length; r++) {
			String row = rows[r];
			for (int c = 0; c < row.length(); ) {
				char ch = row.charAt(c);
				int end = c + 1;
				while (end < row.length() && row.charAt(end) == ch) end++;
				int k = KEYS.indexOf(ch);
				if (k >= 0) g.fill(x + c, y + r, x + end, y + r + 1, pal[k]);
				c = end;
			}
		}
	}

	private QuickIcons() {}
}
