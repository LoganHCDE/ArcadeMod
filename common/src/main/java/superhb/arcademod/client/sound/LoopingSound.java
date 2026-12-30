package superhb.arcademod.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import superhb.arcademod.config.ClientConfig;

/** Music that repeats until it is stopped. It follows the volume set in the machine. */
public class LoopingSound extends AbstractTickableSoundInstance {
	private final float loudness;

	/** @param loudness volume relative to the volume of the machine */
	public LoopingSound (SoundEvent sound, float loudness) {
		super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
		this.loudness = loudness;
		looping = true;
		delay = 0;
		relative = true;
		attenuation = Attenuation.NONE;
		updateVolume();
	}

	private void updateVolume () {
		volume = loudness * ClientConfig.volume() / 100;
	}

	@Override
	public void tick () {
		updateVolume();
	}

	/** A muted loop has to keep running so it can be heard again when the volume is raised. */
	@Override
	public boolean canStartSilent () {
		return true;
	}

	/**
	 * The engine drops every sound of a muted category, but a stream that is still loading starts anyway and keeps its channel.
	 * Trying again every tick would take all channels away from music and jukeboxes.
	 */
	@Override
	public boolean canPlaySound () {
		return Minecraft.getInstance().options.getSoundSourceVolume(getSource()) > 0;
	}

	public void finish () {
		stop();
	}
}
