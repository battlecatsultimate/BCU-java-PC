package io;

import com.jcraft.jogg.Packet;
import com.jcraft.jogg.Page;
import com.jcraft.jogg.StreamState;
import com.jcraft.jogg.SyncState;
import com.jcraft.jorbis.Block;
import com.jcraft.jorbis.Comment;
import com.jcraft.jorbis.DspState;
import com.jcraft.jorbis.Info;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * decodes Ogg Vorbis files to 16 bit PCM directly with JOrbis.<br>
 * This should fix small bugs because we call JOrbis directly instead of through a wrapper.
 * Old method should still be used if this fails.
 * The Java Sound decoder (VorbisSPI) returns no audio at all for very short sounds, because it loses the
 * audio of the last Ogg page, which is the only one for sounds shorter than about a quarter of a second.
 */
public class OggDecoder {

	public static class Result {
		/**
		 * Signed 16 bit little endian samples, channels interleaved
		 */
		public final byte[] pcm;
		public final int channels;
		public final int rate;

		private Result(byte[] pcm, int channels, int rate) {
			this.pcm = pcm;
			this.channels = channels;
			this.rate = rate;
		}
	}

	private static final int BUFFER = 4096;

	public static Result decode(InputStream in) throws IOException {
		SyncState oy = new SyncState();
		StreamState os = new StreamState();
		Page og = new Page();
		Packet op = new Packet();
		Info vi = new Info();
		Comment vc = new Comment();
		DspState vd = new DspState();
		Block vb = new Block(vd);

		oy.init();

		int index = oy.buffer(BUFFER);
		int bytes = in.read(oy.data, index, BUFFER);

		oy.wrote(Math.max(bytes, 0));

		if (oy.pageout(og) != 1)
			throw new IOException("Not an Ogg file");

		os.init(og.serialno());
		vi.init();
		vc.init();

		if (os.pagein(og) < 0 || os.packetout(op) != 1 || vi.synthesis_headerin(vc, op) < 0)
			throw new IOException("Not a Vorbis stream");

		// the 2 other headers, comments and codebooks
		int headers = 0;

		while (headers < 2) {
			while (headers < 2) {
				int result = oy.pageout(og);

				if (result == 0)
					break;

				if (result == 1) {
					os.pagein(og);

					while (headers < 2) {
						result = os.packetout(op);

						if (result == 0)
							break;

						if (result == -1)
							throw new IOException("Corrupt Vorbis header");

						vi.synthesis_headerin(vc, op);
						headers++;
					}
				}
			}

			if (headers >= 2)
				break;

			index = oy.buffer(BUFFER);
			bytes = in.read(oy.data, index, BUFFER);

			if (bytes <= 0)
				throw new IOException("Vorbis headers are incomplete");

			oy.wrote(bytes);
		}

		int channels = vi.channels;
		int convSize = BUFFER / channels;
		byte[] conv = new byte[BUFFER * 2];

		vd.synthesis_init(vi);
		vb.init(vd);

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		float[][][] pcm = new float[1][][];
		int[] pcmIndex = new int[channels];
		long lastGranule = -1;
		boolean eos = false;

		while (!eos) {
			int result = oy.pageout(og);

			if (result == 0) {
				index = oy.buffer(BUFFER);
				bytes = in.read(oy.data, index, BUFFER);

				if (bytes <= 0)
					break;

				oy.wrote(bytes);
				continue;
			}

			// missing or corrupt data, skip it
			if (result == -1)
				continue;

			os.pagein(og);

			while (true) {
				result = os.packetout(op);

				if (result == 0)
					break;

				if (result == -1)
					continue;

				if (vb.synthesis(op) == 0)
					vd.synthesis_blockin(vb);

				int samples;

				while ((samples = vd.synthesis_pcmout(pcm, pcmIndex)) > 0) {
					float[][] p = pcm[0];
					int bout = Math.min(samples, convSize);

					for (int i = 0; i < channels; i++) {
						int ptr = i * 2;
						int start = pcmIndex[i];

						for (int j = 0; j < bout; j++) {
							int val = Math.max(-32768, Math.min(32767, (int) (p[i][start + j] * 32767.0f)));

							conv[ptr] = (byte) val;
							conv[ptr + 1] = (byte) (val >>> 8);
							ptr += 2 * channels;
						}
					}

					out.write(conv, 0, 2 * channels * bout);
					vd.synthesis_read(bout);
				}
			}

			if (og.granulepos() >= 0)
				lastGranule = og.granulepos();

			if (og.eos() != 0)
				eos = true;
		}

		byte[] data = out.toByteArray();

		// the last page tells how many samples the sound really has, the decoder can add some extra at the end
		if (lastGranule > 0 && lastGranule * 2 * channels < data.length) {
			byte[] trimmed = new byte[(int) (lastGranule * 2 * channels)];

			System.arraycopy(data, 0, trimmed, 0, trimmed.length);
			data = trimmed;
		}

		return new Result(data, channels, vi.rate);
	}

}
