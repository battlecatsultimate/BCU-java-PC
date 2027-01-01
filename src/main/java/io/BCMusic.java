package io;

import common.pack.Identifier;
import common.pack.UserProfile;
import common.util.Data;
import common.util.stage.Music;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BCMusic extends Data {
	private static final byte INVALID = 0, CANNON_CHARGE = 1, TOUCH = 2;
	private static final short TOT = 195;
	private static final byte[][] CACHE = new byte[TOT][];
	public final static Map<Identifier<Music>, byte[]> CACHE_CUSTOM = new LinkedHashMap<>();

	public static boolean play = true;
	public static boolean muteBG = false, muteSE = false;
	public static Identifier<Music> music = null;
	public static int VOL_BG = 20, VOL_SE = 20, VOL_UI = 20;
	private static boolean[] secall = new boolean[TOT];

	public static BCPlayer BG;
	private static BCPlayer End;

	private static BCPlayer[] hit;
	private static BCPlayer[] hit1;
	private static BCPlayer[] baseHit;
	private static BCPlayer[] UI;
	// sound ids of the UI players, in the order of INVALID, CANNON_CHARGE, TOUCH
	private static final int[] UI_SOUNDS = { SE_SPEND_FAIL, SE_CANNON_CHARGE, 10 };
	private static final boolean[] uiFailed = new boolean[UI_SOUNDS.length];

	private static boolean h, h1, bh;

	private static final List<BCPlayer> custom = new ArrayList<>();
	protected static Map<Integer, ArrayDeque<BCPlayer>> sounds = new HashMap<>();

	@SuppressWarnings("UnusedAssignment")
	public static void clear() {
		for (ArrayDeque<BCPlayer> clips : sounds.values()) {
			while (true) {
				BCPlayer c = clips.poll();

				if (c != null) {
					c.release();
					c = null;
				} else {
					break;
				}
			}
		}

		if (hit != null) {
			for (int i = 0; i < hit.length; i++) {
				if(hit[i] == null)
					continue;

				hit[i].release();
				hit[i] = null;
			}

			hit = null;
		}

		if (hit1 != null) {
			for (int i = 0; i < hit1.length; i++) {
				if(hit1[i] == null)
					continue;

				hit1[i].release();
				hit1[i] = null;
			}

			hit1 = null;
		}

		if (baseHit != null) {
			for (int i = 0; i < baseHit.length; i++) {
				if(baseHit[i] == null)
					continue;

				baseHit[i].release();
				baseHit[i] = null;
			}

			baseHit = null;
		}

		if (BG != null) {
			BG.release();
			BG = null;
		}

		if (UI != null) {
			for(int i = 0; i < UI.length; i++) {
				if(UI[i] == null)
					continue;

				UI[i].release();
				UI[i] = null;
			}

			UI = null;
		}

		for (int i = 0; i < uiFailed.length; i++)
			uiFailed[i] = false;

		if (End != null) {
			End.release();
			End = null;
		}

		sounds.clear();
		stopCustom();
	}

	public static synchronized void stopCustom() {
		custom.forEach(BCPlayer::release);
		custom.clear();
	}

	public static boolean isMusicOff() {
		return !play || muteBG;
	}
	public static boolean isSoundOff() {
		return !play || muteSE;
	}
	public static synchronized void setMusicOff(boolean off) {
		setSwitches(off, isSoundOff());
	}
	public static synchronized void setSoundOff(boolean off) {
		setSwitches(isMusicOff(), off);
	}
	private static void setSwitches(boolean bg, boolean se) {
		play = true;
		muteBG = bg;
		muteSE = se;
		setBGVol(VOL_BG);

		if (se)
			stopCustom();
	}

	public static synchronized void clickSound() {
		if (isSoundOff() || VOL_SE == 0)
			return;
		try {
			if (CACHE[11] == null)
				loadSound(11, UserProfile.getBCData().musics.get(11), false, 0);
			else
				loadSound(11, CACHE[11]);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static synchronized void endJingle(int sfx) {
		if (End != null)
			return;
		if (BG != null) {
			BG.release();
			BG = null;
		}

		if (isSoundOff() || VOL_UI == 0)
			return;

		try {
			if (CACHE[sfx] == null)
				End = new BCPlayer(openFile(UserProfile.getBCData().musics.get(sfx)), sfx);
			else
				End = new BCPlayer(openFile(CACHE[sfx]), sfx);
			End.setVolume(VOL_UI);
			End.start();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static synchronized void flush(boolean allow) {
		if (hit == null) {
			hit = new BCPlayer[2];

			for (int i = 0; i < hit.length; i++) {
				try {
					hit[i] = new BCPlayer(openFile(UserProfile.getBCData().musics.get(20)), 20);
					hit[i].setVolume(VOL_SE);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}

		if (hit1 == null) {
			hit1 = new BCPlayer[2];

			for (int i = 0; i < hit1.length; i++) {
				try {
					hit1[i] = new BCPlayer(openFile(UserProfile.getBCData().musics.get(21)), 21);
					hit1[i].setVolume(VOL_SE);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}

		if (baseHit == null) {
			baseHit = new BCPlayer[2];

			for (int i = 0; i < baseHit.length; i++) {
				try {
					baseHit[i] = new BCPlayer(openFile(UserProfile.getBCData().musics.get(22)), 22);
					baseHit[i].setVolume(VOL_SE);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}

		for (int i = 0; i < TOT; i++)
			if (secall[i] && allow)
				try {
					if (playUISound(i))
						continue;

					if (CACHE[i] == null)
						loadSound(i, UserProfile.getBCData().musics.get(i), false, 0);
					else
						loadSound(i, CACHE[i]);
				} catch (Exception e) {
					e.printStackTrace();
				}
		secall = new boolean[TOT];
	}

	public static synchronized void play(Identifier<Music> mus) {
		music = mus;
		Music f = Identifier.get(music);
		if (f != null)
			setBG(f);
	}

	public static void preload() {
		for (int i : SE_ALL)
			BCMusic.CACHE[i] = UserProfile.getBCData().musics.get(i).data.getBytes();
	}

	public static synchronized void setBG(Music f) {
		try {
			if (BG != null) {
				BG.release();
			}
			loadSound(-1, f, true, f.loop);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static synchronized void setBGVol(int vol) {
		VOL_BG = vol;

		if (BG != null) {
			BG.setVolume(isMusicOff() ? 0 : vol);
		}
	}

	public static synchronized void setSE(int ind) {
		if (isSoundOff() || VOL_SE == 0)
			return;
		secall[ind] = true;
	}

	public static synchronized void setSE(Identifier<Music> mus) {
		if (isSoundOff() || VOL_SE == 0)
			return;

		if (mus.pack.equals(Identifier.DEF)) {
			setSE(mus.id);
			return;
		}

		try {
			Music m = Identifier.get(mus);
			if (m == null)
				return;
			if (CACHE_CUSTOM.containsKey(mus)) {
				loadSound(-1, CACHE_CUSTOM.get(mus));
			} else {
				Clip c = openFile(m);
				if (c.getMicrosecondLength() < 10_000_000L)
					CACHE_CUSTOM.put(mus, m.data.getBytes());
				loadSound(-1, c);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static synchronized void setSEVol(int vol) {
		VOL_SE = vol;

		for (ArrayDeque<BCPlayer> players : sounds.values()) {
			players.forEach((player) -> player.setVolume(vol));
		}
	}

	public static synchronized void setUIVol(int vol) {
		VOL_UI = vol;

		if(UI != null) {
			for (BCPlayer bcPlayer : UI) {
				if (bcPlayer != null)
					bcPlayer.setVolume(vol);
			}
		}
	}

	public static synchronized void stopAll() {
		if (BG != null)
			BG.stop();

		for (ArrayDeque<BCPlayer> players : sounds.values()) {
			players.forEach(BCPlayer::stop);
		}

		clear();
	}

	private static void loadSound(int ind, byte[] bytes) throws Exception {
        ArrayDeque<BCPlayer> clips = sounds.computeIfAbsent(ind, k -> new ArrayDeque<>());

        BCPlayer player = clips.poll();

		if (player != null) {
			player.rewind();
			player.start();
		} else {
			switch (ind) {
				case SE_SPEND_SUC:
				case SE_SPEND_REF:
					loadSound(ind, openFile(bytes), VOL_UI);
					break;
				case SE_HIT_0:
					if (hit != null) {
						if (h) {
							hit[0].stop();
							hit[0].rewind();
							hit[1].start();
						} else {
							hit[1].stop();
							hit[1].rewind();
							hit[0].start();
						}
						h = !h;
					}
					break;
				case SE_HIT_1:
					if (hit1 != null) {
						if (h1) {
							hit1[0].stop();
							hit1[0].rewind();
							hit1[1].start();
						} else {
							hit1[1].stop();
							hit1[1].rewind();
							hit1[0].start();
						}
						h1 = !h1;
					}
					break;
				case SE_HIT_BASE:
					if (baseHit != null) {
						if (bh) {
							baseHit[0].stop();
							baseHit[0].rewind();
							baseHit[1].start();
						} else {
							baseHit[1].stop();
							baseHit[1].rewind();
							baseHit[0].start();
						}
						bh = !bh;
					}
					break;
				default:
					loadSound(ind, openFile(bytes));
			}
		}
	}

	/**
	 * gets a UI player, it is loaded the first time it is needed and every player loads on its own,
	 * so a sound which can't be loaded doesn't break the other ones
	 * @return the player or null if the sound is muted or couldn't be loaded
	 */
	private static BCPlayer getUI(int index) {
		if (VOL_UI == 0)
			return null;

		if (UI == null)
			UI = new BCPlayer[UI_SOUNDS.length];

		if (UI[index] == null && !uiFailed[index]) {
			int ind = UI_SOUNDS[index];
			BCPlayer player = null;

			try {
				player = new BCPlayer(CACHE[ind] != null ? openFile(CACHE[ind]) : openFile(UserProfile.getBCData().musics.get(ind)), ind);
				player.setVolume(VOL_UI);

				UI[index] = player;
			} catch (Exception e) {
				uiFailed[index] = true;

				if (player != null)
					player.release();

				System.out.println("Failed to load UI sound " + trio(ind) + ".ogg");
				e.printStackTrace();
			}
		}

		return UI[index];
	}

	private static void playUI(int index) {
		BCPlayer player = getUI(index);

		if (player != null)
			player.restart();
	}

	//Plays the sound of a battle button being pressed down
	public static synchronized void playTouch() {
		if (!isSoundOff())
			playUI(TOUCH);
	}

	/**
	 * Plays the sounds that have their own UI player
	 * @return true if the sound was played by an UI player
	 */
	private static boolean playUISound(int ind) {
		switch (ind) {
			case SE_SPEND_FAIL:
				playUI(INVALID);
				return true;
			case SE_CANNON_CHARGE:
				playUI(CANNON_CHARGE);
				return true;
			default:
				return false;
		}
	}

	private static void loadSound(int ind, Clip c) {
		BCPlayer player = new BCPlayer(c, ind);
		player.setVolume(VOL_SE);
		if (ind == -1)
			custom.add(player);

		player.start();
	}

	private static void loadSound(int ind, Clip c, int vol) {
		BCPlayer player = new BCPlayer(c, ind);
		player.setVolume(vol);

		player.start();
	}

	private static void loadSound(int ind, Music file, boolean b, long loop) throws Exception {
		// set ind to -1 to tell it's BG
		if (b) {
			Clip c = openFile(file);
			if (BG != null) {
				BG.stop();
				BG.release();
			}
			BG = new BCPlayer(c, -1, loop);
			BG.setVolume(isMusicOff() ? 0 : VOL_BG);
			c.loop(Clip.LOOP_CONTINUOUSLY);
			BG.start();
			return;
		}

		ArrayDeque<BCPlayer> clips = sounds.get(ind);
		if (clips == null) {
			clips = new ArrayDeque<>();
			sounds.put(ind, clips);
			loadSound(ind, openFile(file));
		} else {
			BCPlayer player = clips.poll();
			if (player != null) {
				player.rewind();
				player.start();
			} else {
				loadSound(ind, openFile(file));
			}
		}
	}

	/**
	 * Opens the sound with {@link OggDecoder}. The Java Sound decoder is only used if that fails,
	 * because it returns nothing for short sounds like 010.ogg and 015.ogg
	 */
	private static Clip openFile(byte[] data) throws Exception {
		try {
			OggDecoder.Result res = OggDecoder.decode(new ByteArrayInputStream(data));

			if (res.pcm.length > 0) {
				AudioFormat format = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, res.rate, 16, res.channels, res.channels * 2, res.rate, false);
				AudioInputStream stream = new AudioInputStream(new ByteArrayInputStream(res.pcm), format, res.pcm.length / format.getFrameSize());
				Clip line = (Clip) AudioSystem.getLine(new DataLine.Info(Clip.class, format));

				line.open(stream);
				stream.close();

				return line;
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return openFileSpi(data);
	}

	private static Clip openFileSpi(byte[] data) throws Exception {
		ByteArrayInputStream is = new ByteArrayInputStream(data);
		AudioInputStream raw = AudioSystem.getAudioInputStream(is);
		AudioFormat rf = raw.getFormat();
		int ch = rf.getChannels();
		float rate = rf.getSampleRate();
		AudioFormat format = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, rate, 16, ch, ch * 2, rate, false);
		AudioInputStream stream = AudioSystem.getAudioInputStream(format, raw);
		DataLine.Info info = new DataLine.Info(Clip.class, format);
		Clip line = (Clip) AudioSystem.getLine(info);
		line.open(stream);
		raw.close();
		stream.close();
		return line;
	}

	private static Clip openFile(Music file) throws Exception {
		return openFile(file.data.getBytes());
	}
}
