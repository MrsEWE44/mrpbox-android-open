/*
 * Copyright 2012 Kulikov Dmitriy
 * Copyright 2017-2020 Nikita Shakarun
 * Copyright 2023 Yury Kharchenko
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package javax.microedition.media;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;

import ru.woesss.j2me.mmapi.FileCacheDataSource;

class InternalDataSource extends FileCacheDataSource {
	InternalDataSource(InputStream stream, String type) throws IllegalArgumentException, IOException {
		super(type);

		final String name = mediaFile.getName();

		try (FileOutputStream out = new FileOutputStream(mediaFile)) {
			byte[] buf = new byte[4096];
			int read;
			while ((read = stream.read(buf)) != -1) {
				out.write(buf, 0, read);
			}
		} catch (IOException e) {
			throw e;
		}
		convertImaWav();
	}

	private static final int[] IMA_STEP = {
			7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31,
			34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130,
			143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449,
			494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411,
			1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026,
			4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487,
			12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767
	};
	private static final int[] IMA_INDEX = {
			-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8
	};

	private void convertImaWav() {
		try {
			byte[] d = readAll(mediaFile);
			if (d.length < 12 || d[0] != 'R' || d[1] != 'I' || d[2] != 'F' || d[3] != 'F') {
				return;
			}
			int rate = 0, blockAlign = 0, channels = 0, fmt = 0;
			int dataOff = -1, dataLen = 0, fact = 0;
			int p = 12;
			while (p + 8 <= d.length) {
				int id = le32(d, p);
				int size = le32(d, p + 4);
				int body = p + 8;
				if (size < 0 || body + size > d.length) break;
				if (id == 0x20746d66) {
					fmt = le16(d, body);
					channels = le16(d, body + 2);
					rate = le32(d, body + 4);
					blockAlign = le16(d, body + 12);
				} else if (id == 0x61746164) {
					dataOff = body;
					dataLen = size;
				} else if (id == 0x74636166) {
					fact = le32(d, body);
				}
				p = body + size + (size & 1);
			}
			if (fmt != 0x11 || channels != 1 || rate <= 0 || blockAlign < 5 || dataOff < 0) {
				return;
			}
			int samplesPerBlock = (blockAlign - 4) * 2 + 1;
			int blocks = dataLen / blockAlign;
			int total = blocks * samplesPerBlock;
			if (fact > 0 && fact < total) total = fact;
			byte[] pcm = new byte[total * 2];
			int out = 0;
			for (int b = 0; b < blocks && out < pcm.length; b++) {
				int bo = dataOff + b * blockAlign;
				int predictor = (short) le16(d, bo);
				int index = d[bo + 2] & 0xFF;
				if (index > 88) index = 88;
				writeShort(pcm, out, predictor); out += 2;
				int q = bo + 4;
				int end = bo + blockAlign;
				while (q + 4 <= end && out < pcm.length) {
					for (int k = 0; k < 4 && out < pcm.length; k++) {
						int v = d[q + k] & 0xFF;
						for (int half = 0; half < 2 && out < pcm.length; half++) {
							int nib = half == 0 ? (v & 0x0F) : (v >> 4);
							int step = IMA_STEP[index];
							int diff = step >> 3;
							if ((nib & 1) != 0) diff += step >> 2;
							if ((nib & 2) != 0) diff += step >> 1;
							if ((nib & 4) != 0) diff += step;
							predictor += (nib & 8) != 0 ? -diff : diff;
							if (predictor > 32767) predictor = 32767;
							else if (predictor < -32768) predictor = -32768;
							index += IMA_INDEX[nib];
							if (index < 0) index = 0;
							else if (index > 88) index = 88;
							writeShort(pcm, out, predictor); out += 2;
						}
					}
					q += 4;
				}
			}
			File pcmFile = new File(mediaFile.getParentFile(), mediaFile.getName() + ".pcm.wav");
			try (FileOutputStream fos = new FileOutputStream(pcmFile)) {
				fos.write(wavHeader(rate, out));
				fos.write(pcm, 0, out);
			}
			mediaFile.delete();
			mediaFile = pcmFile;
		} catch (Throwable t) {
		}
	}

	private static byte[] readAll(File file) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (FileInputStream in = new FileInputStream(file)) {
			byte[] buf = new byte[4096];
			int n;
			while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
		}
		return out.toByteArray();
	}

	private static byte[] wavHeader(int rate, int dataLen) {
		byte[] h = new byte[44];
		h[0]='R'; h[1]='I'; h[2]='F'; h[3]='F';
		put32(h,4,36+dataLen);
		h[8]='W'; h[9]='A'; h[10]='V'; h[11]='E';
		h[12]='f'; h[13]='m'; h[14]='t'; h[15]=' ';
		put32(h,16,16); put16(h,20,1); put16(h,22,1);
		put32(h,24,rate); put32(h,28,rate*2); put16(h,32,2); put16(h,34,16);
		h[36]='d'; h[37]='a'; h[38]='t'; h[39]='a';
		put32(h,40,dataLen);
		return h;
	}

	private static int le16(byte[] d, int o) {
		return (d[o] & 0xFF) | ((d[o+1] & 0xFF) << 8);
	}
	private static int le32(byte[] d, int o) {
		return (d[o]&0xFF) | ((d[o+1]&0xFF)<<8) | ((d[o+2]&0xFF)<<16) | ((d[o+3]&0xFF)<<24);
	}
	private static void put16(byte[] d, int o, int v) { d[o]=(byte)v; d[o+1]=(byte)(v>>8); }
	private static void put32(byte[] d, int o, int v) { d[o]=(byte)v; d[o+1]=(byte)(v>>8); d[o+2]=(byte)(v>>16); d[o+3]=(byte)(v>>24); }
	private static void writeShort(byte[] d, int o, int v) { d[o]=(byte)v; d[o+1]=(byte)(v>>8); }
}
