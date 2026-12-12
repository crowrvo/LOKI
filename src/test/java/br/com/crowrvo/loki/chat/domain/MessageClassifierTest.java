package br.com.crowrvo.loki.chat.domain;

import br.com.crowrvo.loki.chat.bridge.BridgeConfig;
import br.com.crowrvo.loki.chat.tabs.TabsConfig;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MessageClassifierTest {
	private static final Pattern BRIDGE = Pattern.compile(new BridgeConfig().messageRegex);
	private static final TabsConfig.Detection DETECTION = new TabsConfig.Detection();
	private static final MessageClassifier CLASSIFIER = new MessageClassifier(
			Pattern.compile(DETECTION.publicChat),
			Pattern.compile(DETECTION.npc),
			text -> {
				Matcher m = BRIDGE.matcher(text);
				return m.find() && m.group("bot").equalsIgnoreCase("MyBot");
			});

	@ParameterizedTest
	@CsvSource(delimiterString = " => ", textBlock = """
			[315] ᛝ [MVP+] Steve: anyone selling hype? => PUBLIC
			[240] α ♻ [MVP+] Alex: hi => PUBLIC
			[12] Noob_123: hello => PUBLIC
			[VIP] Steve: hi => PUBLIC
			[MVP++] Steve [GLD]: hi => PUBLIC
			Party > [MVP+] Alex: dungeon? => PARTY
			P > Alex: hi => PARTY
			Guild > [VIP] Steve [Officer]: anyone online? => GUILD
			Guild > Steve joined. => GUILD
			Officer > [MVP+] Steve: hi => OFFICER
			Co-op > [MVP+] Steve: hi => COOP
			From [MVP+] Alex: hey => PRIVATE
			To [VIP] Steve: hi => PRIVATE
			Guild > [MVP+] MyBot [G]: | Alex: check this => BRIDGE
			Guild > [MVP+] OtherBot [G]: | Alex: not registered => GUILD
			[NPC] Kat: Your pet is ready! => NPC
			[BOSS] Maxor: WELL WELL WELL => NPC
			[STATUE] Oruo the Omniscient: I am Oruo => NPC
			From now on you will receive notifications. => SYSTEM
			You are playing on profile: Apple => SYSTEM
			Bits: 5 => SYSTEM
			Tip: use /warp hub => SYSTEM
			[Bazaar] Bought 64x Wheat for 100 coins! => SYSTEM
			[Auction] Steve bought Hyperion for 1 coins! => SYSTEM
			RARE DROP! Enchanted Book => SYSTEM
			----------------------------- => SYSTEM
			Welcome to Hypixel SkyBlock! => SYSTEM
			""")
	void classifiesHypixelLines(String text, MessageKind expected) {
		assertEquals(expected, CLASSIFIER.classify(text, false));
	}

	@ParameterizedTest
	@CsvSource(delimiterString = " => ", textBlock = """
			<Steve> hi => PUBLIC
			Server restarting in 5 min => PUBLIC
			""")
	void signedVanillaChatIsPublic(String text, MessageKind expected) {
		assertEquals(expected, CLASSIFIER.classify(text, true));
	}

	@ParameterizedTest
	@CsvSource(delimiterString = " => ", textBlock = """
			[315] ᛝ [MVP+] Steve: anyone selling? => Steve
			[12] Noob_123: hello => Noob_123
			[VIP] Alex [GLD]: hi => Alex
			Party > [MVP+] Alex: dungeon? => Alex
			Guild > [VIP] Steve [Officer]: hi => Steve
			From [MVP+] Alex: hey => Alex
			To Steve: hi => Steve
			<Steve> hi => Steve
			""")
	void findsTheSender(String text, String expected) {
		assertEquals(expected, MessageClassifier.sender(text, CLASSIFIER.classify(text, text.startsWith("<"))));
	}

	@ParameterizedTest
	@CsvSource(delimiterString = " => ", textBlock = """
			[NPC] Kat: Your pet is ready! => x
			Guild > [MVP+] MyBot [G]: | Alex: hi => x
			Bits: 5 => x
			Guild > Steve joined. => x
			""")
	void noSenderWithoutAPlayer(String text, String ignored) {
		assertNull(MessageClassifier.sender(text, CLASSIFIER.classify(text, false)));
	}
}
