package br.com.crowrvo.loki.dev.ui;

import br.com.crowrvo.loki.levelup.ui.SkillXpHud;
import br.com.crowrvo.loki.dialogue.ui.DialogueBox;
import br.com.crowrvo.loki.fishing.ui.SeaCreatureAlert;
import br.com.crowrvo.loki.levelup.ui.LevelUpCinematic;
import br.com.crowrvo.loki.quests.domain.TaskNews;
import br.com.crowrvo.loki.quests.ui.TaskCinematic;
import br.com.crowrvo.loki.discovery.ui.AreaCinematic;
import br.com.crowrvo.loki.loot.domain.LootDrops;
import br.com.crowrvo.loki.loot.ui.LootToasts;
import br.com.crowrvo.loki.party.infra.PartyTracker;
import br.com.crowrvo.loki.slayer.domain.SlayerSession;
import br.com.crowrvo.loki.slayer.infra.SlayerTracker;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Toasts;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TestCommands {
	private static final Map<String, String> DROPS = new LinkedHashMap<>();

	static {
		DROPS.put("rare", "§6§lRARE DROP! §aSlow and Groovy Vinyl §e(§e+92.25)");
		DROPS.put("very_rare", "§9§lVERY RARE DROP!  §7(§r§9Summoning Eye§7) §b(+120% ✯ Magic Find)");
		DROPS.put("crazy_rare", "§d§lCRAZY RARE DROP!  §7(§r§6Warden Heart§7) §b(+312% ✯ Magic Find)");
		DROPS.put("insane", "§c§lINSANE DROP! §r§6Judgement Core §b(+250% ✯ Magic Find)");
		DROPS.put("pray", "§5§lPRAY TO RNGESUS DROP! §r§6Exceedingly Rare Ender Artifact Upgrade §b(+200% ✯ Magic Find)");
		DROPS.put("lifetime", "§5§lPRAY TO RNGESUS DROP! §r§5Overflux Capacitor §b(+200% ✯ Magic Find)");
		DROPS.put("pet", "§5§lPET DROP! §r§5Baby Yeti §b(+80% ✯ Magic Find)");
		DROPS.put("stack", "§9§lVERY RARE DROP! §r§a2x §r§9Enchanted Diamond Block §b(+50% ✯ Magic Find)");
		DROPS.put("reward", "§6§lRARE REWARD! §r§6Recombobulator 3000");
		DROPS.put("catch", "§6§lGREAT CATCH! §r§bYou found a §r§5Fish Affinity Talisman§r§b.");
		DROPS.put("pest", "§eYou received §a66x Enchanted Brown Mushroom §efor killing a §2Slug§e!");
	}

	private static final List<String> RARITIES = List.of("§fEnchanted Cobblestone", "§aEnchanted Diamond", "§9Summoning Eye", "§5Ender Artifact",
			"§6Warden Heart", "§dJudgement Core", "§bDivine Gift", "§cSpecial Item", "§4Very Special Item");

	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		var loot = ClientCommands.literal("loot");
		for (String name : DROPS.keySet()) loot.then(ClientCommands.literal(name).executes(ctx -> drop(ctx, DROPS.get(name))));
		loot.then(ClientCommands.literal("dye").executes(ctx -> drop(ctx, "§6§lWOW! §r§b[MVP§r§d+§r§b] " + Minecraft.getInstance().getUser().getName() + " §r§6found §r§5Carmine Dye §r§8#432§r§6!")));
		loot.then(ClientCommands.literal("ladder").executes(ctx -> {
			for (String step : List.of("rare", "very_rare", "crazy_rare", "insane", "pray", "lifetime")) drop(ctx, DROPS.get(step));
			return 1;
		}));
		loot.then(ClientCommands.literal("all").executes(ctx -> {
			DROPS.values().forEach(line -> drop(ctx, line));
			return 1;
		}));
		loot.then(ClientCommands.literal("rarities").executes(ctx -> {
			for (String item : RARITIES) drop(ctx, "§6§lRARE DROP! " + item + " §b(+100% ✯ Magic Find)");
			return 1;
		}));
		root.then(ClientCommands.literal("test")
				.then(loot)
				.then(ClientCommands.literal("nameplates").executes(TestCommands::nameplates))
				.then(ClientCommands.literal("slayer").executes(TestCommands::slayer))
				.then(ClientCommands.literal("levelup").executes(ctx -> {
					LevelUpCinematic.read("  §r§b§lSKILL LEVEL UP §3Mining §823➜§324");
					LevelUpCinematic.read("  §r§6§lCOLLECTION LEVEL UP §eCoal §eVII");
					LevelUpCinematic.read("  §r§b§lGARDEN MILESTONE §3Mushroom §828➜§329");
					LevelUpCinematic.read("§f                         §r§6§lBESTIARY MILESTONE");
					LevelUpCinematic.read("§f                                   §r§8318§r§8➡§r§e319");
					return 1;
				}).then(ClientCommands.literal("milestone").executes(ctx -> {
					LevelUpCinematic.read("  §r§b§lSKILL LEVEL UP §3Farming §849➜§350");
					LevelUpCinematic.read("§f                         §r§6§lBESTIARY MILESTONE");
					LevelUpCinematic.read("§f                                   §r§8319§r§8➡§r§e320");
					return 1;
				})))
				.then(ClientCommands.literal("area").executes(ctx -> {
					AreaCinematic.show("§6Mining District");
					AreaCinematic.tip("§fTalk to the Lazy Miner§r§f.");
					AreaCinematic.tip("§fPurchase Mining Tools §r§ffrom the §r§6Mining Merchant§r§f.");
					AreaCinematic.tip("§fTravel to the §r§8Coal Mine§r§f.");
					return 1;
				}))
				.then(ClientCommands.literal("task").executes(ctx -> task("  §b§lTASK COMPLETE", "    §6Deep Caverns§7 - §fChapter III", "    §r§7Enter Slimehill", "",
						"    §r§a§lREWARD", "    §r§7§8+§3500 §7Mining Experience", "", "  §6§lCLICK TO CLAIM"))
						.then(ClientCommands.literal("chapter").executes(ctx -> task("  §r§b§lCHAPTER COMPLETE", "    §r§6Golemforge§r§7 - §r§fChapter I", "",
								"    §r§a§lREWARDS", "    §r§fChapter II", "    §r§7§9Travel Scroll to the Golemforge", "    §r§7§8+§aAccess to the §7 §fIron Mine",
								"    §r§7§8+§b5 SkyBlock XP", "§b§l▬▬▬▬▬▬▬▬▬▬"))))
				.then(ClientCommands.literal("seacreature").executes(ctx -> {
					SeaCreatureAlert.read("§b§lIt's a Double Hook!");
					SeaCreatureAlert.read("§cYou hear a massive rumble as Thunder emerges.");
					SeaCreatureAlert.read("§cThe Water Hydra has come to test your strength.");
					return 1;
				}))
				.then(ClientCommands.literal("party").executes(ctx -> party(ctx, "§eYou have joined §b[MVP§c+§b] Technoblade§e's party!", "§eYou'll be partying with: §6[MVP§d++§6] Dinnerbone§e, §a[VIP] jeb_§e, §7Grumm"))
						.then(ClientCommands.literal("leave").executes(ctx -> party(ctx, "§eYou left the party."))))
				.then(ClientCommands.literal("skillxp").executes(ctx -> {
					SkillXpHud.test();
					return 1;
				}))
				.then(ClientCommands.literal("dialogue").executes(ctx -> {
					DialogueBox.test();
					return 1;
				}))
				.then(ClientCommands.literal("toast").executes(ctx -> {
					Toasts.show("§6Cookie Buff §7ran out", true);
					return 1;
				})));
	}

	private static final List<String> MOBS = List.of(
			"§8[§r§7Lv14§r§8] §r§f §r§cSkeleton§r §r§a707§r§f/§r§a707§r§c❤",
			"§8[§r§7Lv17§r§8] §r§9§r§4 §r§cTrash Gobbler§r §r§e587§r§f/§r§a2,000§r§c❤",
			"§8[§r§7Lv231§r§8] §r§a §r§fSven Packmaster IV §r§c312k§r§f/§r§a2M§r§c❤",
			"§2 §r§cPraying Mantis§r §r§a600§r§c❤",
			"§8[§r§7Lv14§r§8] §r§f §r§cSkeleton§r §r§c0§r§f/§r§a707§r§c❤");
	private static final List<Integer> SPAWNED = new ArrayList<>();

	private static int nameplates(CommandContext<FabricClientCommandSource> ctx) {
		var mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return 0;
		for (int id : SPAWNED) mc.level.removeEntity(id, Entity.RemovalReason.DISCARDED);
		SPAWNED.clear();
		var look = mc.player.getViewVector(1f).multiply(1, 0, 1).normalize();
		var side = new Vec3(-look.z, 0, look.x);
		for (int i = 0; i < MOBS.size(); i++) {
			var at = mc.player.position().add(look.scale(4 + i * 2.5)).add(side.scale((i - 2) * 1.5));
			var stand = new ArmorStand(mc.level, at.x, at.y + 1.6, at.z);
			stand.setId(-90_000 - i);
			stand.setInvisible(true);
			stand.setNoGravity(true);
			stand.setCustomName(RawText.fromLegacy(MOBS.get(i), '§'));
			stand.setCustomNameVisible(true);
			mc.level.addEntity(stand);
			SPAWNED.add(stand.getId());
		}
		ctx.getSource().sendFeedback(RawText.fromLegacy("§8[test] §7" + MOBS.size() + " fake mobs in front of you (client only); run again to move them", '§'));
		return 1;
	}

	private static int task(String... lines) {
		TaskNews news = new TaskNews();
		for (String line : lines) {
			TaskNews.News n = news.feed(line, 0);
			if (n != null) TaskCinematic.show(n);
		}
		return 1;
	}

	private static int party(CommandContext<FabricClientCommandSource> ctx, String... lines) {
		for (String line : lines) {
			ctx.getSource().sendFeedback(RawText.fromLegacy("§8[test] §r" + line, '§'));
			PartyTracker.party().read(line);
		}
		return 1;
	}

	private static int slayer(CommandContext<FabricClientCommandSource> ctx) {
		var s = SlayerTracker.session();
		long now = System.currentTimeMillis();
		String boss = "§4Tarantula Broodfather IV";
		long[][] runs = {{260_000, 200_000, 172_000}, {160_000, 100_000, 64_000}};
		for (long[] r : runs) {
			s.update(SlayerSession.read(List.of(List.of("Slayer Quest", boss, "§7(§e300§7/§c1.4k§7) Combat XP"))), now - r[0]);
			s.update(SlayerSession.read(List.of(List.of("Slayer Quest", boss, "Slay the boss!"))), now - r[1]);
			s.update(SlayerSession.read(List.of(List.of("Slayer Quest", boss, "Boss slain!"))), now - r[2]);
		}
		s.chat("   » Spider Slayer LVL 7 - Next LVL in 12,345 XP!", now);
		s.update(SlayerSession.read(List.of(List.of("Slayer Quest", boss, "Slay the boss!"))), now);
		ctx.getSource().sendFeedback(RawText.fromLegacy("§8[test] §7two Broodfather IV kills simulated, boss up now", '§'));
		return 1;
	}

	private static int drop(CommandContext<FabricClientCommandSource> ctx, String line) {
		ctx.getSource().sendFeedback(RawText.fromLegacy("§8[test] §r" + line, '§'));
		LootDrops.Drop drop = LootDrops.parse(line);
		if (drop == null) {
			ctx.getSource().sendError(RawText.fromLegacy("Parser did not read: " + line, '§'));
			return 0;
		}
		LootToasts.show(drop, true);
		return 1;
	}

	private TestCommands() {}
}
