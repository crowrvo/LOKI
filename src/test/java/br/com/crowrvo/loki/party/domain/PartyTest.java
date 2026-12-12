package br.com.crowrvo.loki.party.domain;

import br.com.crowrvo.loki.party.domain.Party.Member;
import br.com.crowrvo.loki.party.domain.Party.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartyTest {
	private static List<String> names(Party p) {
		return p.others().stream().map(Member::name).toList();
	}

	@Test
	void joiningSomeonesPartyMakesThemLeader() {
		Party p = new Party("Crowrvo");
		p.read("§eYou have joined §b[MVP§d+§b] adorearchie§e's party!");
		p.read("§eYou'll be partying with: §6[MVP§d++§6] meowwarchie§e, §a[VIP] Slicz213");
		assertEquals(List.of("adorearchie", "meowwarchie", "Slicz213"), names(p));
		Member leader = p.others().getFirst();
		assertEquals(Role.LEADER, leader.role());
		assertEquals('b', leader.color());
		assertEquals('6', p.others().get(1).color());
		assertFalse(p.selfLeads());
	}

	@Test
	void tracksJoinsLeavesAndTheFinder() {
		Party p = new Party("Crowrvo");
		p.read("§b[MVP§c+§b] Easton93 §ejoined the party.");
		assertTrue(p.selfLeads());
		p.read("Party Finder > Glowcube73 joined the group! (Combat Level 48)");
		p.read("§a[VIP+] Slicz213 §ehas been removed from the party.");
		assertEquals(List.of("Easton93", "Glowcube73"), names(p));
		p.read("§b[MVP+] Easton93 §ehas left the party.");
		p.read("Glowcube73 has left the party.");
		assertFalse(p.inParty());
	}

	@Test
	void readsThePartyList() {
		Party p = new Party("Crowrvo");
		p.read("§6Party Members (3)");
		p.read("§eParty Leader: §b[MVP§d+§b] adorearchie §a●");
		p.read("§eParty Moderators: §b[MVP§c+§b] Crowrvo §a● ");
		p.read("§eParty Members: §a[VIP] Slicz213§a ● §7Fire_Claws_§c ●");
		assertEquals(List.of("adorearchie", "Slicz213", "Fire_Claws_"), names(p));
		assertEquals(Role.MODERATOR, p.members().get(1).role());
	}

	@Test
	void transfersDisbandsAndLearnsFromChat() {
		Party p = new Party("Crowrvo");
		p.read("§9Party §8> §b[MVP§d+§b] CatgirlKatie§f: uhh");
		assertEquals(List.of("CatgirlKatie"), names(p));
		p.read("The party was transferred to [MVP+] CatgirlKatie by [MVP+] Crowrvo");
		assertEquals(Role.LEADER, p.others().getFirst().role());
		p.read("Party Leader, [MVP++] meowwarchie, summoned you to their server.");
		assertEquals("meowwarchie", p.others().getFirst().name());
		p.read("[MVP+] meowwarchie has disbanded the party!");
		assertFalse(p.inParty());
		p.read("§9Party §8> §b[MVP§d+§b] adorearchie§f: Leaped to Crowrvo! §8(§7x§r2§8)");
		assertEquals(List.of("adorearchie"), names(p));
		assertTrue(p.read("You left the party."));
		assertFalse(p.inParty());
	}
}
