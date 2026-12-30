package superhb.arcademod.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import superhb.arcademod.ArcadeMod;
import superhb.arcademod.platform.Platform;

/** Looks for a newer version once per start and tells the player in the chat. */
final class UpdateChecker {
	private static final URI UPDATES = URI.create("https://raw.githubusercontent.com/LoganHCDE/ArcadeMod/update/update.json");
	private static final String DOWNLOADS = "https://github.com/LoganHCDE/ArcadeMod/releases/latest";

	@Nullable
	private static volatile String newVersion;

	private UpdateChecker () {}

	static void start () {
		HttpClient client = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(5))
				.followRedirects(HttpClient.Redirect.NORMAL)
				.build();
		HttpRequest request = HttpRequest.newBuilder(UPDATES).timeout(Duration.ofSeconds(10)).build();
		client.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
			if (response.statusCode() != 200) return;
			String latest = findLatest(JsonParser.parseString(response.body()).getAsJsonObject(), SharedConstants.getCurrentVersion().getName());
			if (latest != null && isNewer(latest, Platform.INSTANCE.modVersion())) newVersion = latest;
		}).exceptionally(error -> {
			ArcadeMod.LOGGER.debug("Could not check for updates", error);
			return null;
		});
	}

	/** Reads the newest version from the update format shared by Forge and NeoForge. */
	@Nullable
	static String findLatest (JsonObject updates, String minecraftVersion) {
		String key = minecraftVersion + "-latest";
		JsonElement versions = updates.get("promos");
		if (versions == null || !versions.isJsonObject()) return null;
		JsonElement version = versions.getAsJsonObject().get(key);
		return version != null && version.isJsonPrimitive() && version.getAsJsonPrimitive().isString() ? version.getAsString() : null;
	}

	/** Compares versions such as 3.0.1 number by number. Anything after a dash or plus is ignored. */
	static boolean isNewer (String candidate, String current) {
		int[] a = parse(candidate);
		int[] b = parse(current);
		if (a == null || b == null) return false;
		for (int i = 0; i < a.length; i++) {
			if (a[i] != b[i]) return a[i] > b[i];
		}
		return false;
	}

	@Nullable
	private static int[] parse (String version) {
		// The full version appears in chat, including the suffix.
		if (version.length() > SharedConstants.MAX_CHAT_LENGTH || !version.matches("\\d{1,9}(?:\\.\\d{1,9}){0,2}(?:[-+][a-zA-Z0-9.+-]+)?")) return null;
		int[] numbers = new int[3];
		String[] parts = version.split("[-+]", 2)[0].split("\\.");
		for (int i = 0; i < parts.length; i++) numbers[i] = Integer.parseInt(parts[i]);
		return numbers;
	}

	static void announce (Minecraft minecraft) {
		String version = newVersion;
		if (version == null || minecraft.player == null) return;
		newVersion = null;
		minecraft.player.displayClientMessage(Component.translatable("text.arcademod.update", version).withStyle(ChatFormatting.GOLD), false);
		minecraft.player.displayClientMessage(Component.translatable("text.arcademod.download").withStyle(style -> style
				.withColor(ChatFormatting.GREEN)
				.withUnderlined(true)
				.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, DOWNLOADS))), false);
	}
}
