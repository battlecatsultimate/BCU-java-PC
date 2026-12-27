package page.battle;

import common.CommonStatic;
import common.CommonStatic.BCAuxAssets;
import common.CommonStatic.BattleConst;
import common.battle.BattleField;
import common.battle.CameraMove;
import common.battle.FeverMode;
import common.battle.InfoText;
import common.battle.StageBasis;
import common.battle.attack.ContAb;
import common.battle.attack.ContWaveAb;
import common.battle.data.DataEnemy;
import common.battle.data.Orb;
import common.battle.entity.*;
import common.pack.Identifier;
import common.system.P;
import common.system.SymCoord;
import common.system.VImg;
import common.system.fake.FakeGraphics;
import common.system.fake.FakeImage;
import common.system.fake.FakeTransform;
import common.util.Data;
import common.util.ImgCore;
import common.util.Res;
import common.util.anim.AnimU;
import common.util.pack.EffAnim;
import common.util.pack.bgeffect.BackgroundEffect;
import common.util.stage.CastleImg;
import common.util.unit.Form;
import main.MainBCU;
import page.RetFunc;
import utilpc.PP;
import utilpc.awt.FG2D;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.PathIterator;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

public interface BattleBox {

	class BBPainter implements BattleConst {

		private static final float exp = 0.9f, sprite = 0.8f;
		private static final short road_h = 156; // in p
		private static final short off = 200;
		private static final byte DEP = 4, wave = 28;
		private static final short castw = 128, casth = 256;
		private static final short c0y = -130, c1y = -130, c2y = -258;
		private static final short[] cany = new short[] { -134, -134, -134, -250, -250, -134, -134, -134 };
		private static final byte[] canx = new byte[] { 0, 0, 0, 64, 64, 0, 0, 0 };
		private static final DecimalFormat df = new DecimalFormat("00.00");
		private static final byte bar = 8;
		private static final byte BOTTOM_GAP = 48;

		public static void drawNyCast(FakeGraphics gra, int y, int x, float siz, int[] inf) {
			BCAuxAssets aux = CommonStatic.getBCAssets();
			FakeImage bimg = aux.main[2][inf[2]].getImg();
			int bw = bimg.getWidth();
			int bh = bimg.getHeight();
			int cy = (int) (y + c0y * siz);
			gra.drawImage(bimg, x, cy, (int) (bw * siz), (int) (bh * siz));
			bimg = aux.main[0][inf[0]].getImg();
			bw = bimg.getWidth();
			bh = bimg.getHeight();
			cy = (int) (y + c2y * siz);
			gra.drawImage(bimg, x, cy, (int) (bw * siz), (int) (bh * siz));
			bimg = aux.main[1][inf[1]].getImg();
			bw = bimg.getWidth();
			bh = bimg.getHeight();
			cy = (int) (y + c1y * siz);
			gra.drawImage(bimg, x, cy, (int) (bw * siz), (int) (bh * siz));
		}

		public final BattleField bf;

		public int pt = -1;

		protected final OuterBox page;
		protected final BattleBox box;

		protected float corr, unir; // siz = pix/p;

		private StageBasis sb;
		private final int maxW;
		private final int maxH = 510 * 3;
		private final int minH = 510; // in p
		private int midh, prew, preh; // in pix
		private final StageNamePainter snam;

		private float minSiz = -1;
		private float maxSiz = -1;

		private float groundHeight = -1;

		private P mouse; // in pix

		/**
		 * Dragged time for calculating velocity of cursor
		 */
		public int dragFrame = 0;
		/**
		 * Boolean which tells mouse is dragging or not
		 */
		public boolean dragging = false;

		private final BCAuxAssets aux = CommonStatic.getBCAssets();

		private final ArrayList<ContAb> efList = new ArrayList<>();

		private final SymCoord sym = new SymCoord(null, 0, 0, 0, 0);
		private final P p = new P(0, 0);

		public BBPainter(OuterBox bip, BattleField bas, BattleBox bb) {
			page = bip;
			bf = bas;
			box = bb;
			maxW = (int) (bas.sb.st.len * ratio + off * 2);
			snam = new StageNamePainter(bas.sb.st.toString());
			sb = bas.sb;
		}

		public void click(Point p, int button) {
		}

		public void draw(FakeGraphics g) {
			sb = bf.sb;

			int w = box.getWidth();
			int h = box.getHeight();

			calculateSiz(w, h);

			if (prew != w || preh != h) {
				clear();
				prew = w;
				preh = h;
			}

			regulate();

			if (applyCamera(w, h))
				regulate();

			ImgCore.set(g);
			P rect = setP(box.getWidth(), box.getHeight());
			sb.bg.draw(g, rect, sb.pos, midh, bf.sb.siz, (int) Math.ceil(groundHeight + (CommonStatic.getConfig().twoRow ? (h * 0.75 / 10.0) : 0) - sb.shakeOffset - getCameraOffset()));

			float midY = groundHeight / minSiz;
			float y = maxH * bf.sb.siz - midh;

			if(CommonStatic.getConfig().drawBGEffect)
				sb.registerBattleDimension(midY, h / minSiz);

			if(CommonStatic.getConfig().twoRow)
				midY += (h * 0.75f / 10f);

			if(CommonStatic.getConfig().drawBGEffect && sb.bgEffect != null) {
				sb.bgEffect.preDraw(g, setP(sb.pos, y), bf.sb.siz, midY);
			}

			drawCastle(g);
			if(sb.cannon == sb.maxCannon && sb.canon.id == 0) {
				drawCannonRange(g);
			}

			drawEntity(g);

			drawCastleHealthIndicator(g);

			if(CommonStatic.getConfig().drawBGEffect && sb.bgEffect != null) {
				sb.bgEffect.postDraw(g, setP(sb.pos, y), bf.sb.siz, midY);
			}

			if(sb.bg.overlay != null) {
				drawBGOverlay(g, midY);
			}

			drawFeverEffect(g, sb.fever, box.getWidth(), box.getHeight());

			drawBtm(g);
			drawTop(g);
			drawInfoTexts(g);
		}

		public float getX(float x) {
			return (x * ratio + off) * bf.sb.siz + sb.pos;
		}

		public void calculateSiz(int w, int h) {
			minSiz = 0;
			maxSiz = Float.MAX_VALUE;

			minSiz = getReulatedSiz(minSiz, w, h);
			maxSiz = getReulatedSiz(maxSiz, w, h);

			groundHeight = (h * 2 / 10f) * (1 - minSiz/maxSiz);
		}

		private float getReulatedSiz(float size, int w, int h) {
			if (size * minH > h)
				size = 1f * h / minH;
			if (size * maxH < h)
				size = 1f * h / maxH;
			if (size * maxW < w)
				size = 1f * w / maxW;

			return size;
		}

		public void regulate() {
			int w = box.getWidth();
			int h = box.getHeight();

			if (bf.sb.siz < minSiz)
				bf.sb.siz = minSiz;

			if (bf.sb.siz >= maxSiz)
				bf.sb.siz = maxSiz;

			if (sb.pos > 0)
				sb.pos = 0;

			if (maxW * bf.sb.siz + sb.pos < w)
				sb.pos = (int) (w - maxW * bf.sb.siz);

			midh = h + (int) (groundHeight * (bf.sb.siz - maxSiz) / (maxSiz - minSiz));

			if(CommonStatic.getConfig().twoRow)
				midh = (int) (midh - h * 0.75f / 10f);

			midh = (int) (midh + sb.shakeOffset + getCameraOffset());
		}

		// state of the camera movement caused by abilities
		private CameraMove camMove = null;
		private boolean camControl = false, camFree = false, camHasHome = false;
		// center of the view (independent of the zoom), zoom and vertical offset
		private float camC, camS, camY, homeC, homeS, originC, originY;
		private int camTick = 0;

		private float getCameraOffset() {
			return -camY * ratio * bf.sb.siz;
		}

		/**
		 * moves the camera according to {@link StageBasis#camera}
		 * @return true if the camera got changed
		 */
		private boolean applyCamera(int w, int h) {
			int steps = Math.max(0, Math.min(30, sb.cameraTick - camTick));
			camTick = sb.cameraTick;

			CameraMove m = sb.camera;

			if (m != camMove) {
				camMove = m;

				if (m != null && !m.done()) {
					if (!camControl || camFree) {
						camS = bf.sb.siz;
						camC = (w / 2f - sb.pos) / camS;
					}
					// without a parent the movement starts from the current position of the camera
					originC = camC;
					originY = camControl && !camFree ? camY : 0;


					if (!m.goBack)
						camHasHome = false;
					else if (!camHasHome) {
						homeC = camC;
						homeS = camS;
						camHasHome = true;
					}

					camControl = true;
					camFree = false;
				}
			}

			if (!camControl)
				return false;

			if (m == null) {
				camControl = false;
				camHasHome = false;
				camY = 0;
				return true;
			}

			boolean active = !m.done();
			// horizontal position and zoom are only controlled while moving or returning
			boolean move = !camFree && (active || camHasHome);

			float tc = camC, ts = camS, ty = 0;

			if (move) {
				if (active) {
					if (m.zoom > 0)
						ts = minSiz + (maxSiz - minSiz) * (m.zoom - 1) / 99f;

					if (m.target != null)
						tc = m.target.pos * ratio + off;
					else if (m.parent == CameraMove.NO_PARENT)
						tc = originC;
					else if (m.parent == CameraMove.UNIT_BASE)
						tc = maxW;
					else
						tc = 0;

					// bases are the edges of the field, so they are clamped before the offset is added
					tc = clampCenter(tc, ts, w) + m.x * ratio;
					ty = m.parent == CameraMove.NO_PARENT ? originY + m.y : m.y;
				} else {
					ts = homeS;
					tc = homeC;
				}

				ts = Math.max(minSiz, Math.min(maxSiz, ts));
				tc = clampCenter(tc, ts, w);
			}

			float k = 1f - (float) Math.pow(1f - m.speed / 100f, steps);

			camC += (tc - camC) * k;
			camS += (ts - camS) * k;
			camY += (ty - camY) * k;

			boolean arrived = Math.abs(tc - camC) * camS < 1f && Math.abs(ts - camS) < 0.002f && Math.abs(ty - camY) < 1f;

			if (move) {
				bf.sb.siz = arrived ? ts : camS;
				sb.pos = Math.round(w / 2f - (arrived ? tc : camC) * bf.sb.siz);
			}

			if (!active && arrived) {
				camControl = false;
				camHasHome = false;
				camY = 0;
			}

			return true;
		}

		private float clampCenter(float center, float siz, int w) {
			float half = w / 2f / siz;

			return Math.max(half, Math.min(maxW - half, center));
		}

		/**
		 * called when the player tries to move the camera
		 * @return false if the camera is locked
		 */
		private boolean takeCamera() {
			if (!camControl)
				return true;

			if (!camFree && camMove != null && camMove.lock)
				return false;

			camFree = true;
			camHasHome = false;

			return true;
		}

		public void reset() {
			pt = bf.sb.time;
			box.reset();
		}

		private void adjust(int w, int s) {
			int h = box.getHeight();

			sb.pos += w;

			bf.sb.siz = (float) (bf.sb.siz * Math.pow(exp, s));

			if(bf.sb.siz * minH > h) {
				bf.sb.siz = maxSiz;
			}

			if(bf.sb.siz * maxH < h) {
				bf.sb.siz = minSiz;
			}

			if(bf.sb.siz * maxW < w) {
				bf.sb.siz = w * 1f / maxW;
			}
		}

		private void clear() {
			pt = -1;
			bf.sb.siz = 0;
			sb.pos = 0;
			midh = 0;
		}

		private SymCoord setSym(FakeGraphics g, float r, float x, float y, int t) {
			sym.g = g;
			sym.r = r;
			sym.x = x;
			sym.y = y;
			sym.type = t;

			return sym;
		}

		private P setP(float x, float y) {
			p.x = x;
			p.y = y;

			return p;
		}

		private void drawBtm(FakeGraphics g) {
			int w = box.getWidth();
			int h = box.getHeight();
			int cw = 0;
			int time = (sb.time / 5) % 2;
			int mtype = sb.money < sb.upgradeCost ? 0 : time == 0 ? 1 : 2;
			if (sb.work_lv >= 8)
				mtype = 2;
			FakeImage left = aux.battle[0][mtype].getImg();
			int ctype = sb.cannon == sb.maxCannon && time == 0 ? 1 : 0;
			FakeImage right = aux.battle[1][ctype].getImg();
			cw += left.getWidth();
			cw += right.getWidth();
			cw += aux.slot[0].getImg().getWidth() * 5;
			float r = 1f * w / cw;
			float avah = h * (10 - bar) / 10f;
			float hr = avah / left.getHeight();
			corr = hr = Math.min(r, hr);
			int ih = (int) (hr * left.getHeight());
			int iw = (int) (hr * left.getWidth());
			g.drawImage(left, - BOTTOM_GAP * hr, h - ih, iw, ih);
			iw = (int) (hr * right.getWidth());
			ih = (int) (hr * right.getHeight());
			g.drawImage(right, w - iw + BOTTOM_GAP * hr, h - ih, iw, ih);
			Res.getCost(sb.getUpgradeCost(), mtype > 0, setSym(g, hr, hr * 5, h - hr * 5, 2));
			Res.getWorkerLv(sb.work_lv, mtype > 0, setSym(g, hr, hr * 5, h - hr * 130, 0));
			int hi = h;
			float marg = 0;
			if (ctype == 0)
				for (int i = 0; i < 10 * sb.cannon / sb.maxCannon; i++) {
					FakeImage img = aux.battle[1][2 + i].getImg();
					iw = (int) (hr * img.getWidth());
					ih = (int) (hr * img.getHeight());
					marg += hr * img.getHeight() - ih;
					if (marg > 0.5) {
						marg--;
						ih++;
					}
					hi -= ih;
					g.drawImage(img, w - iw + BOTTOM_GAP * hr, hi, iw, ih);
				}
			if(sb.cannon == sb.maxCannon) {
				FakeImage fire = aux.battle[1][getFireLang()+ctype].getImg();

				int fw = (int) (hr * fire.getWidth());
				int fh = (int) (hr * fire.getHeight());

				g.drawImage(fire, w - fw - 4 * hr, h - fh - 4 * hr, fw, fh);
			}
			//Decide lineup icon's size, 0.675 is guessed value by comparing BC and BCU
			hr = avah * 0.675f / aux.slot[0].getImg().getHeight();
			//Make lineup won't cover cannon button and money upgrade button
			hr = Math.min(hr, (box.getWidth() - iw * 2f) / aux.slot[0].getImg().getWidth() / 5.9f);

			float term = hr * aux.slot[0].getImg().getWidth() * 0.2f;

			if(!CommonStatic.getConfig().twoRow) {
				if(sb.isOneLineup) {
					drawLineup(g, w, h, hr, term, false, 0);
				} else {
					drawLineup(g, w, h, hr, term, true, 1-sb.frontLineup);
					drawLineup(g, w, h, hr, term, false, sb.frontLineup);
				}
			} else {
				float termh = hr * aux.slot[0].getImg().getHeight() * 0.1f;

				drawLineupWithTwoRows(g, w, h ,hr, term, termh);
			}

			unir = hr;
		}

		private int getFireLang() {
			switch (CommonStatic.getConfig().lang) {
				case ZH:
					return 18;
				case KR:
					return 16;
				case JP:
					return 12;
				default:
					return 14;
			}
		}

		private void drawLineupWithTwoRows(FakeGraphics g, int w, int h, float hr, float term, float termh) {
			int iw;
			int ih;
			int imw;
			int imh;

			for (int i = 0; i < 2; i++) {
				for(int j = 0; j < 5; j++) {
					Form f = sb.b.lu.fs[i][j];
					FakeImage img = f == null ? aux.slot[0].getImg() : f.anim.getUni().getImg();

					iw = (int) (hr * img.getWidth());
					ih = (int) (hr * img.getHeight());

					imw = iw;
					imh = ih;

					if(sb.selectedUnit[0] != -1 && sb.selectedUnit[0] == i && sb.selectedUnit[1] == j) {
						switch (sb.buttonDelay) {
							case 3:
								imw = (int) (imw * 0.95);
								imh = (int) (imh * 0.95);
								break;
							case 4:
								imw = (int) (imw * 1.05);
								imh = (int) (imh * 1.05);
						}
					}

					int x = (w - iw * 5) / 2 + iw * (j % 5) + (int) (term * ((j % 5) - 2));
					int y = (int) (h - (2 - i) * (ih + termh));

					g.drawImage(img, x - (imw - iw) / 2f, y - (imh - ih) / 2f, imw, imh);

					if(f == null)
						continue;

					int pri = sb.elu.price[i][j];
					if (sb.elu.priceDownOrb[i][j] > 0 && sb.elu.tick[i][j] == 1)
						pri -= pri * sb.elu.priceDownOrb[i][j] / 100;
					boolean canPlay = pri != -1 && sb.maxCatSpawns != 0 && (sb.maxRarityNum[f.unit.rarity] == -1 || sb.entityCountRar(f.unit.rarity) < sb.maxRarityNum[f.unit.rarity] - f.du.getWill()) && !sb.isCatLimitReached(i, j);

					if (!canPlay)
						g.colRect(x, y, iw, ih, 255, 0, 0, 100);

					int cool = sb.elu.cool[i][j];

					boolean b = pri > sb.money || cool > 0;

					if (b && !sb.summonerSummoned[i][j])
						g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 0, 0, 0, 100);
					if (sb.locks[i][j])
						g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 0, 255, 0, 100);

					if (sb.summonerSummoned[i][j]) {
						List<Entity> summoners = sb.findEntitiesOf(i, j).stream().filter(e -> e.anim.dead >= 0).collect(Collectors.toList());
						if (sb.spiritSummoned[i][j] || !summoners.isEmpty()) {
							g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 64, 0, 0, 160);
						} else {
							if (sb.spiritEmphasizeCount[i][j] % 2 == 0) {
								g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 30, 92, 123, 100);
							} else {
								g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 50, 153, 205, 100);
							}

							if (sb.spiritCooldown[i][j] == 0) {
								FakeImage summonText = aux.spiritSummon[Res.decideLocale().ordinal()].getImg();

								int stw = (int) (summonText.getWidth() * hr);
								int sth = (int) (summonText.getHeight() * hr);

								g.drawImage(summonText, (int) (x + (iw - stw) / 2.0), (int) (y + (ih - sth) / 2.0), stw, sth);

								int alpha = (int) (64 * (-0.5 * Math.cos(Math.PI / 15 * (bf.sb.spiritEmphasizeStartTime[i][j] - bf.sb.time)) + 0.5));

								g.setComposite(FakeGraphics.MASK, alpha, 0);

								g.drawImage(summonText, (int) (x + (iw - stw) / 2.0), (int) (y + (ih - sth) / 2.0), stw, sth);

								g.setComposite(FakeGraphics.DEF, 0, 0);
							}
						}
					}

					if (cool > 0) {
						int maxC = sb.elu.maxC[i][j];
						int dw = (int) (hr * 10);
						int dh = (int) (hr * 12);

						float cd = 1f * cool / maxC;

						int xw = (int) (cd * (iw - dw * 2));
						int xw2 = (int) (iw - dw * 2);

						g.colRect(x + iw - dw - xw2, y + ih - dh * 2, xw2, dh, 0, 0, 0, -1);

						float barX = (x + dw + 2f);
						float barY = (y + ih - dh * 2) + 2f;
						float barW = Math.max(0, (iw - dw * 2 - xw) - 4);
						float barH = dh - 4;

						int[] delay = sb.cdDelayVisual[i][j];

						if (delay[1] > 0) {
							float delayCd = 1f * delay[0] / maxC;
							int xw3 = (int) (delayCd * (iw - dw * 2));
							float delayW = (iw - dw * 2 - xw3) - 4;
							g.colRect(barX, barY, delayW, barH, 255, 0, 0, -1);
						}

						g.colRect(barX, barY, barW, barH, 0, 255, 255, -1);

						if (delay[3] > 0) {
							int delayBar = -delay[2];
							float delayCd = 1f * (maxC - delayBar - (10 - delay[3])) / maxC;
							float xw3 = (int) (delayCd * (iw - dw * 2));
							float delayW = (iw - dw * 2 - xw3) - 4;

							float prevCd = 1f * (delayBar + (10 - delay[3]) + sb.elu.cool[i][j]) / maxC;
							float prevXw = (int) (prevCd * (iw - dw * 2));
							float prevBarW = (iw - dw * 2 - prevXw);

							g.colRect(barX + prevBarW, barY, delayW, barH, 255, 255, 0, -1);
						}
					} else if (canPlay && !sb.summonerSummoned[i][j]) {
						Res.getCost(pri / 100, !b, setSym(g, hr, x + iw, y + ih, 3));
						if (sb.elu.tick[i][j] == 1) {
							int[][] orbs = sb.b.lu.map.get(f.unit.id).getOrbs();
							float orbX = 0;
                            for (int[] orb : orbs) {
                                if (orb[0] < Data.ORB_DEATH_SURGE)
                                    continue;
                                FakeImage orbBall = aux.TRAITS[1][Orb.reverse(orb[1])];
                                FakeImage orbIcon = aux.TYPES[1][orb[0]];
                                float ballW = orbBall.getWidth() * hr;
                                float iconW = orbIcon.getWidth() * hr;
                                float ballH = orbBall.getHeight() * hr;
                                float iconH = orbIcon.getHeight() * hr;
                                g.setRenderingHint(3, 2);
                                g.drawImage(orbBall, x - 4f + orbX,
                                        y + 2f - (ballH / 3f), ballW, ballH);
                                g.drawImage(orbIcon, x - 4f + (orbX) + (ballW - iconW) / 2f,
                                        y + 2f - (ballH / 3f) + (ballH - iconH) / 2f, iconW, iconH);
                                orbX += ballW;
                            }
							if (sb.time - sb.frameOffCd[i][j] < 10) {
								float diff = sb.time - sb.frameOffCd[i][j]; // first frame: 100%

								g.setComposite(FakeGraphics.BLEND, (int) Math.max(0, 256 * (1f - 0.1f * diff)), 1);
								FakeImage glowBox = aux.battle[1][22].getImg();
								float glowW = glowBox.getWidth() * hr * (1f + Math.min(0.12f, 0.02f * diff));
								float glowH = glowBox.getHeight() * hr * (1f + Math.min(0.12f, 0.02f * diff));
								g.drawImage(glowBox, x + (iw - glowW) / 2f, y + (ih - glowH) / 2f, glowW, glowH);
								g.setComposite(FakeGraphics.DEF, 0, 0);
							}
						}
					}
					if (sb.maxRarityNum[f.unit.rarity] != -1) {
						Res.getRarity(f.unit.rarity, setSym(g, hr, x + iw * 1.1f, y + ih / 4f, 3));
					}
				}
			}
		}

		private void drawLineup(FakeGraphics g, int w, int h, float hr, float term, boolean isBehind, int index) { // TODO: ability orb vfx
			int iw;
			int ih;
			int imw;
			int imh;

			for (int i = 0; i < 5; i++) {
				Form f = sb.b.lu.fs[index][i];
				FakeImage img = f == null ? aux.slot[0].getImg() : f.anim.getUni().getImg();
				iw = (int) (hr * img.getWidth());
				ih = (int) (hr * img.getHeight());

				imw = iw;
				imh = ih;

				if(sb.selectedUnit[0] != -1 && sb.selectedUnit[0] == index && sb.selectedUnit[1] == i) {
					switch (sb.buttonDelay) {
						case 3:
							imw = (int) (imw * 0.95);
							imh = (int) (imh * 0.95);
							break;
						case 4:
							imw = (int) (imw * 1.05);
							imh = (int) (imh * 1.05);
					}
				}

				int x = (w - iw * 5) / 2 + iw * i + (int) (term * (i - 2) + (index == 0 ? 0 : (term / 2)));
				int y = h - ih - (isBehind ? 0 : (int) (ih * 0.1));

				//Check if lineup is changing
				if(sb.changeFrame != -1) {
					if(sb.changeFrame >= sb.changeDivision) {
						float dis = isBehind ? ih * 0.5f : sb.goingUp ? ih * 0.4f : ih * 0.6f;

						y = (int) (y + (dis / sb.changeDivision) * (sb.changeDivision * 2 - sb.changeFrame) * (isBehind ? 1 : -1) * (sb.goingUp ? 1 : -1));
					} else {
						float dis = isBehind ? ih * 0.5f : sb.goingUp ? ih * 0.6f : ih * 0.4f;

						y = (int) (y + (dis - (dis / sb.changeDivision) * (sb.changeDivision - sb.changeFrame)) * (isBehind ? -1 : 1) * (sb.goingUp ? 1 : -1));
					}
				}

				g.drawImage(img, x - (imw - iw) / 2f, y - (imh - ih) / 2f, imw, imh);

				if (f == null)
					continue;

				int pri = sb.elu.price[index][i];

				if (pri == -1 || (!isBehind && sb.isCatLimitReached(index, i)))
					g.colRect(x, y, iw, ih, 255, 0, 0, 100);

				if (sb.elu.priceDownOrb[index][i] > 0 && sb.elu.tick[index][i] == 1)
					pri -= pri * sb.elu.priceDownOrb[index][i] / 100;

				int cool = sb.elu.cool[index][i];
				boolean b = isBehind || pri > sb.money || cool > 0;

				if (b && !sb.summonerSummoned[index][i])
					g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 0, 0, 0, 100);

				if (sb.locks[index][i])
					g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 0, 255, 0, 100);

				if (sb.summonerSummoned[index][i]) {
					List<Entity> summoners = sb.findEntitiesOf(index, i).stream().filter(e -> e.anim.dead >= 0).collect(Collectors.toList());
					if (sb.spiritSummoned[index][i] || !summoners.isEmpty()) {
						g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 64, 0, 0, 160);
					} else {
						if (sb.spiritEmphasizeCount[index][i] % 2 == 0) {
							g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 30, 92, 123, 100);
						} else {
							g.colRect((int) (x - (imw - iw) / 2.0), (int) (y - (imh - ih) / 2.0), imw, imh, 50, 153, 205, 100);
						}

						if (!isBehind && sb.spiritCooldown[index][i] == 0) {
							FakeImage summonText = aux.spiritSummon[Res.decideLocale().ordinal()].getImg();

							int stw = (int) (summonText.getWidth() * hr);
							int sth = (int) (summonText.getHeight() * hr);

							g.drawImage(summonText, (int) (x + (iw - stw) / 2.0), (int) (y + (ih - sth) / 2.0), stw, sth);

							int alpha = (int) (64 * (-0.5 * Math.cos(Math.PI / 15 * (sb.spiritEmphasizeStartTime[index][i] - sb.time)) + 0.5));

							g.setComposite(FakeGraphics.MASK, alpha, 0);

							g.drawImage(summonText, (int) (x + (iw - stw) / 2.0), (int) (y + (ih - sth) / 2.0), stw, sth);

							g.setComposite(FakeGraphics.DEF, 0, 0);
						}
					}
				}

				if(!isBehind) {
					if (cool > 0) {
						int dw = (int) (hr * 10);
						int dh = (int) (hr * 12);

						float cd = 1f * cool / sb.elu.maxC[index][i];

						int xw = (int) (cd * (iw - dw * 2));
						int xw2 = iw - dw * 2;

						g.colRect(x + iw - dw - xw2, y + ih - dh * 2, xw2, dh, 0, 0, 0, -1);
						g.colRect((x + dw + 2f), (y + ih - dh * 2) + 2f, (iw - dw * 2 - xw) - 4, dh - 4, 0, 255, 255, -1);
					} else if (pri != -1 && !sb.summonerSummoned[index][i]) {
						Res.getCost(pri / 100, !b, setSym(g, hr, x + iw, y + ih, 3));
						if (sb.elu.tick[index][i] == 1) {
							int[][] orbs = sb.b.lu.map.get(f.unit.id).getOrbs();
							float orbX = 0;
							for (int[] orb : orbs) {
								if (orb[0] < Data.ORB_DEATH_SURGE)
									continue;
								FakeImage orbBall = aux.TRAITS[1][Orb.reverse(orb[1])];
								FakeImage orbIcon = aux.TYPES[1][orb[0]];
								float ballW = orbBall.getWidth() * hr;
								float iconW = orbIcon.getWidth() * hr;
								float ballH = orbBall.getHeight() * hr;
								float iconH = orbIcon.getHeight() * hr;
								g.setRenderingHint(3, 2);
								g.drawImage(orbBall, x - 4f + orbX,
										y + 2f - (ballH / 3f), ballW, ballH);
								g.drawImage(orbIcon, x - 4f + (orbX) + (ballW - iconW) / 2f,
										y + 2f - (ballH / 3f) + (ballH - iconH) / 2f, iconW, iconH);
								orbX += ballW;
							}
							if (sb.time - sb.frameOffCd[index][i] < 10) {
								float diff = sb.time - sb.frameOffCd[index][i]; // first frame: 100%

								g.setComposite(FakeGraphics.BLEND, (int) Math.max(0, 256 * (1f - 0.1f * diff)), 1);
								FakeImage glowBox = aux.battle[1][22].getImg();
								float glowW = glowBox.getWidth() * hr * (1f + Math.min(0.12f, 0.02f * diff));
								float glowH = glowBox.getHeight() * hr * (1f + Math.min(0.12f, 0.02f * diff));
								g.drawImage(glowBox, x + (iw - glowW) / 2f, y + (ih - glowH) / 2f, glowW, glowH);
								g.setComposite(FakeGraphics.DEF, 0, 0);
							}
						}
					}
				}
			}
		}

		private void drawCannonRange(FakeGraphics g) {
			FakeImage range = aux.battle[1][20].getImg();
			FakeImage cann = aux.battle[1][21].getImg();

			float rang = sb.ubase.pos + 100 + 56 * 4;
			for(int i = 0; i < sb.b.t().tech[Data.LV_CRG]+2; i++)
				rang -= 405;

			rang = Math.max(rang, sb.ebase.pos * ratio - off / 2f);
			rang = getX(rang);

			float rw = range.getWidth() * 0.75f * bf.sb.siz;
			float rh = range.getHeight()  * 0.85f * bf.sb.siz;

			//102 is guessed value, making range indicator on ground
			g.drawImage(range, rang, midh - rh - 102 * bf.sb.siz, rw, rh);

			int rtime = (int) (sb.time / 1.5) % 4;

			float canw = cann.getWidth() * 0.75f * bf.sb.siz;
			float canh = cann.getHeight() * 0.75f * bf.sb.siz;

			g.drawImage(cann, rang + rw / 2f - canw / 2f, midh - canh - rh - 102 * bf.sb.siz - Math.abs(rtime - 2) * 8 * bf.sb.siz, canw, canh);
		}

		private void drawCastle(FakeGraphics gra) {
			FakeTransform at = gra.getTransform();
			boolean drawCast = sb.ebase instanceof Entity;
			int posy = (int) (midh - road_h * bf.sb.siz);
			int posx = (int) ((sb.ebase.pos * ratio + off) * bf.sb.siz + sb.pos);

			float shake = 0f;

			if(sb.ebase.health <= 0 || (drawCast ? ((EEnemy) sb.ebase).hit : ((ECastle) sb.ebase).hit) > 0) {
				shake = (2 + (sb.time % 2 * -4)) * bf.sb.siz;
			}

			if (!drawCast) {
				Identifier<CastleImg> cind = sb.st.castle;
				VImg cast = Identifier.getOr(cind, CastleImg.class).img;
				FakeImage bimg = cast.getImg();
				int bw = (int) (bimg.getWidth() * bf.sb.siz);
				int bh = (int) (bimg.getHeight() * bf.sb.siz);
				gra.drawImage(bimg, posx - bw + shake, posy - bh, bw, bh);
			} else {
				if(sb.temp_inten == 0 || (sb.ebase.getAbi() & Data.AB_TIMEI) == 0) {
					posx = (int) getX(sb.ebase.pos);

					((Entity) sb.ebase).anim.draw(gra, setP(posx + shake, posy), bf.sb.siz * sprite);

					if(sb.ebase.health > 0)
						((Entity) sb.ebase).anim.drawEff(gra, setP(posx + shake, posy), bf.sb.siz * sprite);
				}
			}
			gra.setTransform(at);

			posx = (int) (((sb.st.len - 800) * ratio + off) * bf.sb.siz + sb.pos);

			shake = 0f;

			if(sb.ubase.health <= 0 || ((ECastle)sb.ubase).hit > 0) {
				shake = (2 + (sb.time % 2 * -4)) * bf.sb.siz;
			}

			drawNyCast(gra, (int) (midh - road_h * bf.sb.siz), (int) (posx + shake), bf.sb.siz, sb.nyc);
		}

		private void drawCastleHealthIndicator(FakeGraphics gra) {
			int posy = (int) (midh - road_h * bf.sb.siz);
			int posx = (int) ((sb.ebase.pos * ratio + off) * bf.sb.siz + sb.pos);

			if (sb.ebase instanceof Entity && ((Entity) sb.ebase).data instanceof DataEnemy) {
				posx = (int) (posx - castw * bf.sb.siz / 2);

				AnimU<?> anim = ((Entity) sb.ebase).data.getPack().anim;

				if(anim != null && anim.mamodel.confs.length > 1) {
					posx = (int) (posx + anim.mamodel.confs[1][2] * 2.5 * anim.mamodel.parts[0][8] / anim.mamodel.ints[0] * bf.sb.siz * ratio);
					posy = (int) (posy + anim.mamodel.confs[1][3] * 2.5 * anim.mamodel.parts[0][9] / anim.mamodel.ints[0] * bf.sb.siz * ratio);
				}
			} else {
				posx = (int) (posx - castw * bf.sb.siz * 1.15);
				posy = (int) (posy - casth * bf.sb.siz * 0.95 + aux.num[5][0].getImg().getHeight() * bf.sb.siz);
			}

			Res.getBase(sb.ebase, setSym(gra, bf.sb.siz * 0.8f, posx, posy, 0), bf.sb.st.trail);

			posy = (int) (midh - road_h * bf.sb.siz - casth * bf.sb.siz - aux.num[5][0].getImg().getHeight() * bf.sb.siz);
			posx = (int) (((sb.st.len - 800) * ratio + off) * bf.sb.siz + sb.pos);

			Res.getBase(sb.ubase, setSym(gra, bf.sb.siz * 0.8f, posx, posy, 0), false);
		}

		@SuppressWarnings("UseBulkOperation")
		private void drawEntity(FakeGraphics gra) {
			for(int i = 0; i < sb.lw.size(); i++) {
				efList.add(sb.lw.get(i));
			}

			int w = box.getWidth();
			int h = box.getHeight();

			FakeTransform at = gra.getTransform();

			float psiz = bf.sb.siz * sprite;

			CommonStatic.getConfig().battle = true;

			for(int i = 0; i < sb.le.size(); i++) {
				Entity e = sb.le.get(i);

				if(e.dead)
					continue;

				int dep = e.currentLayer * DEP;

				while(efList.size() > 0f) {
					ContAb wc = efList.get(0);

					if(wc.layer + 1 <= e.currentLayer) {
						drawEff(gra, wc, at, psiz);
						efList.remove(0);
					} else
						break;
				}

				gra.setTransform(at);

				float p = getX(e.pos);
				float y = midh - (road_h - dep) * bf.sb.siz;

				e.anim.draw(gra, setP(p, y), psiz);

				gra.setTransform(at);

				if(e.anim.corpse == null || e.anim.corpse.type == EffAnim.ZombieEff.BACK) {
					e.anim.drawEff(gra, setP(p, y), bf.sb.siz);
				}
			}

			for(int i = 0; i < sb.le.size(); i++) {
				Entity e = sb.le.get(i);

				if(e.dead)
					continue;

				if(e.anim.smoke != null && !e.anim.smoke.done()) {
					gra.setTransform(at);

					float sx = getX(e.anim.smokeX);
					float sy = midh - (road_h - e.anim.smokeLayer * DEP + 75f) * bf.sb.siz;

					e.anim.smoke.draw(gra, setP(sx, sy), psiz * 1.2f);
				}
			}

			if(sb.ebase instanceof Entity) {
				if(sb.temp_inten == 0 || (sb.ebase.getAbi() & Data.AB_TIMEI) > 0) {
					if(((Entity) sb.ebase).anim.smoke != null && !((Entity) sb.ebase).anim.smoke.done()) {
						gra.setTransform(at);

						float sx = getX(((Entity) sb.ebase).anim.smokeX);
						float sy = midh - (road_h - ((Entity) sb.ebase).anim.smokeLayer * DEP + 100f) * bf.sb.siz;

						((Entity) sb.ebase).anim.smoke.draw(gra, setP(sx, sy), psiz * 1.2f);
					}
				}
			} else if(sb.ebase instanceof ECastle) {
				if(sb.temp_inten == 0 && ((ECastle) sb.ebase).smoke != null && !((ECastle) sb.ebase).smoke.done()) {
					gra.setTransform(at);

					float sx = getX(((ECastle) sb.ebase).smokeX);
					float sy = midh - (road_h - ((ECastle) sb.ebase).smokeLayer * DEP + 100f) * bf.sb.siz;

					((ECastle) sb.ebase).smoke.draw(gra, setP(sx, sy), psiz * 1.2f);
				}
				if(sb.temp_inten == 0 && ((ECastle) sb.ebase).guard != null && !((ECastle) sb.ebase).guard.done()) { // TODO (visuals): match exact visuals in-game
					gra.setTransform(at);

					float sx = getX(sb.ebase.pos + 25f);
					float sy = midh - (road_h - 3 * DEP + 50f) * bf.sb.siz;

					((ECastle) sb.ebase).guard.draw(gra, setP(sx, sy), psiz * 1.2f);
				}
			}

			if(sb.ubase instanceof ECastle) {
				if(sb.temp_inten == 0 && ((ECastle) sb.ubase).smoke != null && !((ECastle) sb.ubase).smoke.done()) {
					gra.setTransform(at);

					float sx = getX(((ECastle) sb.ubase).smokeX);
					float sy = midh - (road_h - ((ECastle) sb.ubase).smokeLayer * DEP + 100f) * bf.sb.siz;

					((ECastle) sb.ubase).smoke.draw(gra, setP(sx, sy), psiz * 1.2f);
				}
			}

			while(efList.size() > 0f) {
				drawEff(gra, efList.get(0), at, psiz);
				efList.remove(0);
			}

			for(int i = 0; i < sb.lea.size(); i++) {
				EAnimCont eac = sb.lea.get(i);

				int dep = eac.layer * DEP;

				gra.setTransform(at);
				float p = getX(eac.pos);
				float y = midh - (road_h - dep) * bf.sb.siz;

				if (eac instanceof WaprCont) {
					float dx = ((WaprCont) eac).dire == -1 ? -27 * bf.sb.siz : -24 * bf.sb.siz;
					eac.draw(gra, setP(p + dx, y - 24 * bf.sb.siz), psiz);
				} else {
					eac.draw(gra, setP(p, y), psiz);
				}
			}

			if(sb.ebase.health <= 0) {
				for(int i = 0; i < sb.ebaseSmoke.size(); i++) {
					EAnimCont eac = sb.ebaseSmoke.get(i);

					gra.setTransform(at);
					float p = getX(eac.pos);
					float y = midh - (road_h - DEP * eac.layer) * bf.sb.siz;

					eac.draw(gra, setP(p, y), psiz * 1.2f);
				}
			}

			if(sb.ubase.health <= 0) {
				for(int i = 0; i < sb.ubaseSmoke.size(); i++) {
					EAnimCont eac = sb.ubaseSmoke.get(i);

					gra.setTransform(at);
					float p = getX(eac.pos);
					float y = midh - (road_h - DEP * eac.layer) * bf.sb.siz;

					eac.draw(gra, setP(p, y), psiz * 1.2f);
				}
			}

			gra.setTransform(at);
			int can = cany[sb.canon.id];
			int disp = canx[sb.canon.id];
			setP(getX(sb.ubase.pos) + disp * bf.sb.siz, midh + (can - road_h) * bf.sb.siz);
			sb.canon.drawBase(gra, p, psiz);
			gra.setTransform(at);
			setP(getX(sb.canon.pos), midh - road_h * bf.sb.siz);
			sb.canon.drawAtk(gra, p, psiz);
			gra.setTransform(at);
			if (sb.sniper != null && sb.sniper.enabled) {
				setP(getX(sb.sniper.getPos()), midh - road_h * bf.sb.siz);
				sb.sniper.drawBase(gra, p, psiz);
				gra.setTransform(at);
			}

			if (sb.temp_inten > 0) {
				gra.setComposite(FakeGraphics.GRAY, 0, 0);
				gra.fillRect(0, 0, w, h);

				if((sb.ebase.getAbi() & Data.AB_TIMEI) != 0) {
					float shake = 0f;

					if(sb.ebase.health <= 0 || (sb.ebase instanceof ECastle && ((ECastle) sb.ebase).hit > 0) || (sb.ebase instanceof EEnemy && ((EEnemy) sb.ebase).hit > 0)) {
						shake = (2 + (sb.time % 2 * -4)) * bf.sb.siz;
					}

					if (sb.ebase instanceof Entity) {
						int posx = (int) getX(sb.ebase.pos);
						int posy = (int) (midh - road_h * bf.sb.siz);

						((Entity) sb.ebase).anim.draw(gra, setP(posx + shake, posy), bf.sb.siz * sprite);

						if(((Entity) sb.ebase).anim.smoke != null) {
							((Entity) sb.ebase).anim.smoke.draw(gra, setP(posx + shake, posy), bf.sb.siz * sprite);
						}

						if (sb.ebase.health > 0 && (((Entity) sb.ebase).anim.corpse == null || ((Entity) sb.ebase).anim.corpse.type == EffAnim.ZombieEff.BACK))
							((Entity) sb.ebase).anim.drawEff(gra, setP(posx + shake, posy), bf.sb.siz * sprite);
					}
				}

				for(int i = 0; i < sb.le.size(); i ++) {
					Entity e = sb.le.get(i);

					if(e.dead)
						continue;

					if ((e.getAbi() & Data.AB_TIMEI) > 0) {
						int dep = e.currentLayer * DEP;

						gra.setTransform(at);

						float p = getX(e.pos);
						float y = midh - (road_h - dep) * bf.sb.siz;

						e.anim.draw(gra, setP(p, y), psiz);

						if(e.anim.smoke != null && e.anim.smokeLayer != -1 && !e.anim.smoke.done()) {
							gra.setTransform(at);

							e.anim.smoke.draw(gra, setP(p, midh - (road_h - e.anim.smokeLayer * DEP + 75f) * bf.sb.siz), psiz);
						}

						gra.setTransform(at);

						if(e.anim.corpse == null || e.anim.corpse.type == EffAnim.ZombieEff.BACK) {
							e.anim.drawEff(gra, setP(p, y), bf.sb.siz);
						}
					}
				}

				for(int i = 0; i < sb.lea.size(); i++) {
					EAnimCont eac = sb.lea.get(i);

					if (!(eac instanceof WaprCont) || !((WaprCont) eac).timeImmune)
						continue;

					int dep = eac.layer * DEP;

					gra.setTransform(at);
					float p = getX(eac.pos);
					float y = midh - (road_h - dep) * bf.sb.siz;

					float dx = ((WaprCont) eac).dire == -1 ? -27 * bf.sb.siz : -24 * bf.sb.siz;
					eac.draw(gra, setP(p + dx, y - 24 * bf.sb.siz), psiz);
				}
			}
			gra.setTransform(at);
			CommonStatic.getConfig().battle = false;
		}

		private void drawEff(FakeGraphics gra, ContAb wc, FakeTransform at, float pSiz) {
			int dep = wc.layer * DEP;

			gra.setTransform(at);

			float p = (wc.pos * ratio + off) * bf.sb.siz + sb.pos;

			if(wc instanceof ContWaveAb)
				p -= wave * bf.sb.siz;

			float y = midh - (road_h - dep) * bf.sb.siz;

			wc.draw(gra, setP(p, y), pSiz);
		}

		private void drawTop(FakeGraphics g) {
			int w = box.getWidth();
			SymCoord sym = setSym(g, 1, w-aux.num[0][0].getImg().getHeight() * 0.2f, aux.num[0][0].getImg().getHeight() * 0.2f, 1);
			P p = Res.getMoney(sb.getMoney(), sb.getMaxMoney(), sym);
			int ih = (int) p.y + (int) (aux.num[0][0].getImg().getHeight()*0.3);
			int n = 0;
			FakeImage bimg = aux.battle[2][1].getImg();
			int ow = (int) (aux.num[0][0].getImg().getHeight() * 0.2);
			int cw = (int) (bimg.getWidth() * 1.1);
			if ((sb.conf[0] & 2) > 0 && sb.sniper != null) {
				bimg = aux.battle[2][sb.sniper.enabled ? 2 : 4].getImg();
				g.drawImage(bimg, w - cw - ow, ih);
				n++;
			}
			bimg = aux.battle[2][1].getImg();
			if ((sb.conf[0] & 1) > 0) {
				g.drawImage(bimg, w - cw * (n + 1) - ow, ih);
				n++;
			}

			if(page.getSpeed() > 0) {
				bimg = aux.battle[2][page.getSpeed() == 1 ? 0 : page.getSpeed() + 3].getImg();

				int offset = page.getSpeed() == 1 ? 0 : 11;

				g.drawImage(bimg, w - cw * (1 + n) - offset - ow, ih - offset);
			} else {
				bimg = aux.battle[2][3].getImg();
				for (int i = 0; i < Math.abs(page.getSpeed()); i++)
					g.drawImage(bimg, w - cw * (i + 1 + n) - ow, ih);
			}

			if (CommonStatic.getConfig().stageName && snam.img != null) {
				g.drawImage(snam.img, box.getHeight() * 0.005f, box.getHeight() * 0.01f, snam.img.getWidth() * 1.25f, snam.img.getHeight() * 1.125f);
				if(bf.sb.st.timeLimit != 0)
					drawTime(g, snam.img.getHeight() * 0.9f);
			} else if(bf.sb.st.timeLimit != 0)
				drawTime(g, 0);

			if (bf.sb.maxCatSpawns != -1)
				drawMaxSpawn(g);

			drawFeverHud(g, sb.fever, w, box.getHeight(), sb.time);
		}
		private final HashMap<String, FakeImage> infoImgs = new HashMap<>();

		private FakeImage getInfoImage(String full, int visible, int color, boolean defaultFont) {
			String key = defaultFont + ":" + color + ":" + visible + ":" + full;

			if (infoImgs.containsKey(key))
				return infoImgs.get(key);

			if (infoImgs.size() > 256)
				infoImgs.clear();

			String part = full.substring(0, visible);
			FakeImage img = defaultFont ? snam.generateDefaultImage(part, full, color) : snam.generateInfoImage(part, full, color);

			infoImgs.put(key, img);

			return img;
		}

		/**
		 * draws the texts of {@link StageBasis#infoTexts}
		 */
		private void drawInfoTexts(FakeGraphics g) {
			if (sb.infoTexts.isEmpty())
				return;

			int w = box.getWidth();
			int h = box.getHeight();
			float refScale = h / 720f;

			for (InfoText t : sb.infoTexts) {
				float base = t.defaultFont ? snam.getDefaultScale() : snam.getInfoScale();
				String full = t.defaultFont ? t.text.replaceAll("\\p{Cntrl}", " ") : snam.sanitize(t.text);

				if (base <= 0f || full.trim().isEmpty())
					continue;

				int visible = t.getVisibleChars(full.length());
				float alpha = t.getAlpha();

				if (visible <= 0 || alpha <= 0f)
					continue;

				// don't cut a symbol which takes two chars in half
				if (visible < full.length() && Character.isHighSurrogate(full.charAt(visible - 1)))
					visible++;

				FakeImage fullImg = getInfoImage(full, full.length(), t.color, t.defaultFont);
				FakeImage img = visible >= full.length() ? fullImg : getInfoImage(full, visible, t.color, t.defaultFont);

				if (fullImg == null || img == null)
					continue;

				float s = base * refScale * t.size;

				float bx = w / 2f;
				float by = h / 2f;

				if (t.parent != null) {
					bx = getX(t.parent.pos);
					by = midh - (road_h - t.parent.currentLayer * DEP) * bf.sb.siz;
				}

				// the full text decides the position, so typewriter text does not move while it is written
				float left = bx + t.x * refScale - fullImg.getWidth() * s / 2f;
				float top = by + t.y * refScale - fullImg.getHeight() * s / 2f;

				if (alpha < 1f)
					g.setComposite(FakeGraphics.TRANS, (int) (alpha * 255), 0);

				g.drawImage(img, left, top, img.getWidth() * s, img.getHeight() * s);

				if (alpha < 1f)
					g.setComposite(FakeGraphics.DEF, 0, 0);
			}
		}

		// fever HUD rendering
		private static final float FEVER_SCREEN_H = 640f;
		private static final float FEVER_POINTS_W = 268f, FEVER_POINTS_H = 42f, FEVER_POINTS_Y = 13.5f;
		private static final float FEVER_POINTS_CAP_L = 20f, FEVER_POINTS_CAP_R = 21f;
		private static final float FEVER_ICON_X = 14f, FEVER_ICON_Y = 5f;
		private static final float FEVER_DIGIT_RIGHT = 234f, FEVER_DIGIT_Y = 6.5f, FEVER_DIGIT_ADVANCE = 17f;
		private static final float FEVER_GAUGE_W = 308f, FEVER_GAUGE_H = 46f, FEVER_GAUGE_Y = 73.5f;
		private static final float FEVER_GAUGE_INNER_X = 7f, FEVER_GAUGE_INNER_Y = 7f, FEVER_GAUGE_INNER_W = 294f, FEVER_GAUGE_INNER_H = 32f;
		// the full gauge switches between its two looks every this many frames
		private static final int FEVER_FLASH_FRAMES = 4;

		/**
		 * Draws the fever dojo points and the fever gauge on the top middle of the screen
		 * @param w     width of the screen
		 * @param h     height of the screen
		 * @param frame current frame of the battle
		 */
		private void drawFeverHud(FakeGraphics g, FeverMode fever, int w, int h, int frame) {
			if (fever == null || !fever.isEnabled() || !aux.hasFeverHud())
				return;
			float s = h / FEVER_SCREEN_H;
			drawFeverPoints(g, fever.points, w, s);
			drawFeverGauge(g, fever, w, s, frame);
		}

		/**
		 * Draws the effect that is shown when fever mode starts
		 */
		private void drawFeverEffect(FakeGraphics g, FeverMode fever, int w, int h) {
			if (fever == null || fever.effect == null)
				return;
			FakeTransform at = g.getTransform();
			P pos = P.newP(w / 2f, h / 2f);
			fever.effect.draw(g, pos, h / FEVER_SCREEN_H);
			P.delete(pos);
			g.setTransform(at);
			g.delete(at);
		}

		private void drawFeverPoints(FakeGraphics g, int points, int w, float s) {
			float x = (w - FEVER_POINTS_W * s) / 2f;
			float y = FEVER_POINTS_Y * s;
			// both ends and the middle are placed on rounded edges, so there are no seams between them
			int x0 = Math.round(x);
			int x1 = Math.round(x + FEVER_POINTS_CAP_L * s);
			int x2 = Math.round(x + (FEVER_POINTS_W - FEVER_POINTS_CAP_R) * s);
			int x3 = Math.round(x + FEVER_POINTS_W * s);
			int y0 = Math.round(y);
			int y1 = Math.round(y + FEVER_POINTS_H * s);
			g.drawImage(aux.feverPoints[0].getImg(), x0, y0, x1 - x0, y1 - y0);
			g.drawImage(aux.feverPoints[1].getImg(), x1, y0, x2 - x1, y1 - y0);
			g.drawImage(aux.feverPoints[2].getImg(), x2, y0, x3 - x2, y1 - y0);
			FakeImage icon = aux.feverPoints[3].getImg();
			g.drawImage(icon, x + FEVER_ICON_X * s, y + FEVER_ICON_Y * s, icon.getWidth() * s, icon.getHeight() * s);
			int[] val = getDigits(points);
			float dw = aux.num[1][0].getImg().getWidth();
			float dx = x + (FEVER_DIGIT_RIGHT - (val.length - 1) * FEVER_DIGIT_ADVANCE - dw) * s;
			for (int i = 0; i < val.length; i++) {
				FakeImage digit = aux.num[1][val[i]].getImg();
				g.drawImage(digit, dx + i * FEVER_DIGIT_ADVANCE * s, y + FEVER_DIGIT_Y * s, digit.getWidth() * s, digit.getHeight() * s);
			}
		}

		private void drawFeverGauge(FakeGraphics g, FeverMode fever, int w, float s, int frame) {
			boolean flash = fever.isActive() && (frame / FEVER_FLASH_FRAMES) % 2 == 1;
			float x = (w - FEVER_GAUGE_W * s) / 2f;
			float y = FEVER_GAUGE_Y * s;
			// the full gauge is drawn first, the part that isn't filled is covered with the empty bar
			g.drawImage(aux.feverGauge[flash ? 3 : 2].getImg(), x, y, FEVER_GAUGE_W * s, FEVER_GAUGE_H * s);
			float innerW = FEVER_GAUGE_INNER_W * s;
			float filled = Math.round(fever.getGauge() * innerW);
			if (filled < innerW)
				g.drawImage(aux.feverGauge[1].getImg(), x + FEVER_GAUGE_INNER_X * s + filled, y + FEVER_GAUGE_INNER_Y * s, innerW - filled, FEVER_GAUGE_INNER_H * s);
			FakeImage label = aux.feverGauge[0].getImg();
			float lw = label.getWidth() * s, lh = label.getHeight() * s;
			g.drawImage(label, x + (FEVER_GAUGE_W * s - lw) / 2f, y + (FEVER_GAUGE_H * s - lh) / 2f, lw, lh);
		}

		private int[] getDigits(long value) {
			String str = Long.toString(Math.max(0, value));
			int[] ans = new int[str.length()];

			for (int i = 0; i < ans.length; i++)
				ans[i] = str.charAt(i) - '0';

			return ans;
		}

		private void drawTime(FakeGraphics g, float nameheight) {
			P p = P.newP(box.getHeight() * 0.01f, box.getHeight() * 0.01f + nameheight);
			float ratio = box.getHeight() * 0.1f / aux.timer[0].getImg().getHeight();

			float timeLeft = bf.sb.st.timeLimit * 60f - bf.sb.time / 30f;

			int min = (int) timeLeft / 60;

			timeLeft -= min * 60f;

			FakeImage separator = aux.timer[10].getImg();
			FakeImage zero = aux.timer[0].getImg();

			if(timeLeft < 0 || min < 0) {
				for(int i = 0; i < 3; i ++) {
					g.drawImage(zero, p.x, p.y, zero.getWidth() * ratio, zero.getHeight() * ratio);
					p.x += zero.getWidth() * ratio;
					g.drawImage(zero, p.x, p.y, zero.getWidth() * ratio, zero.getHeight() * ratio);
					p.x += zero.getWidth() * ratio;
					if(i != 2) {
						g.drawImage(separator, p.x, p.y, separator.getWidth() * ratio, separator.getHeight() * ratio);
						p.x += separator.getWidth() * ratio;
					}
				}

				return;
			}

			if(min < 100) {
				FakeImage m = aux.timer[min/10].getImg();

				g.drawImage(m, p.x, p.y, m.getWidth() * ratio, m.getHeight() * ratio);
				p.x += m.getWidth() * ratio;

				m = aux.timer[min%10].getImg();

				g.drawImage(m, p.x, p.y, m.getWidth()*ratio, m.getHeight()*ratio);
				p.x += m.getWidth() * ratio;
			}

			g.drawImage(separator, p.x, p.y, separator.getWidth() * ratio, separator.getHeight() * ratio);
			p.x += separator.getWidth() * ratio;

			FakeImage m;

			String time = df.format(timeLeft);

			for(int i = 0; i < time.length(); i++) {
				if((time.charAt(i)) == '.' || (time.charAt(i)) == ',') {
					g.drawImage(separator, p.x, p.y, separator.getWidth() * ratio, separator.getHeight() * ratio);
					p.x += separator.getWidth() * ratio;
				} else {
					int index = Character.getNumericValue(time.charAt(i));

					if(index == -1) {
						throw new IllegalStateException("Invalid index : "+index+" | Tried to convert char : " + time.charAt(i));
					}

					m = aux.timer[index].getImg();

					g.drawImage(m, p.x, p.y, m.getWidth()*ratio, m.getHeight()*ratio);
					p.x += m.getWidth() * ratio;
				}
			}

			P.delete(p);
		}

		protected synchronized void drawMaxSpawn(FakeGraphics gra) {
			P p = P.newP(box.getWidth() / 2.1f, box.getHeight() * 0.01f);
			float ratio = box.getHeight() * 0.1f / aux.timer[0].getImg().getHeight() * 0.8f;

			FakeImage current = aux.maxcat[10].getImg();
			FakeImage descriptor = aux.maxcat[11].getImg();
			String maxSpawns = String.valueOf(sb.maxCatSpawns);

			p.x -= maxSpawns.length() * aux.maxcat[0].getImg().getWidth() * ratio;

			gra.drawImage(current, p.x, p.y + 10f * ratio, current.getWidth() * ratio, current.getHeight() * ratio);
			int nWidth = 0;
			for (int i = 0; i < maxSpawns.length(); i++) {
				FakeImage n = aux.maxcat[maxSpawns.charAt(i) - '0'].getImg();
				gra.drawImage(n, p.x + (4f + current.getWidth() + n.getWidth() * i) * ratio, p.y, n.getWidth() * ratio, n.getHeight() * ratio);
				nWidth += n.getWidth();
			}
			gra.drawImage(descriptor, p.x + (7f + current.getWidth() + nWidth) * ratio, p.y + 10f * ratio, descriptor.getWidth() * ratio, descriptor.getHeight() * ratio);
			P.delete(p);
		}

		protected synchronized void drawBGOverlay(FakeGraphics gra, float midY) {
			if(sb.bg.overlay == null)
				return;

			gra.gradRectAlpha(sb.pos, - (int) (maxH * bf.sb.siz - midh - midY * bf.sb.siz), (int) ((sb.st.len * ratio + 400) * bf.sb.siz), (int) ((BackgroundEffect.BGHeight * 3 + midY) * bf.sb.siz), sb.pos, 0, sb.bg.overlayAlpha, sb.bg.overlay[1], sb.pos, (int) (BackgroundEffect.BGHeight * 3 * bf.sb.siz - maxH * bf.sb.siz + midh + midY * bf.sb.siz), sb.bg.overlayAlpha, sb.bg.overlay[0]);
		}

		protected synchronized void drag(Point p, int button) {
			if (mouse != null) {
				P temp = new PP(p);
				if (takeCamera())
					adjust((int) (temp.x - mouse.x), 0);
				mouse.setTo(temp);
				reset();
			}
		}

		protected synchronized void press(Point p) {
			mouse = new PP(p);
		}

		protected synchronized void release() {
			dragging = false;
			dragFrame = 0;
			mouse = null;
		}

		private synchronized void wheeled(Point p, int ind) {
			if (!takeCamera())
				return;

			int w = box.getWidth();
			int h = box.getHeight();
			float psiz = bf.sb.siz * (float) Math.pow(exp, ind);

			if(psiz * minH > h)
				psiz = maxSiz / bf.sb.siz;
			else if(psiz * maxH < h)
				psiz = minSiz / bf.sb.siz;
			else if(psiz * maxW < w)
				psiz = minSiz / bf.sb.siz;
			else
				psiz = (float) Math.pow(exp, ind);

			int dif = -(int) ((p.x - sb.pos) * (psiz - 1));
			adjust(dif, ind);
			reset();
		}

	}

	class StageNamePainter {
		private final FakeImage img;
		private static Font font;
		private static final float strokeWidth = 12f;
		private static final byte space = 30;
		private static final byte xGap = 5;
		private static final byte yGap = 2;

		public static void read() {
			try {
				File f = CommonStatic.ctx.getAssetFile("/fonts/stage_font.otf");
				if (!f.exists()) {
					System.out.println("Error creating font: Couldn't find stage font file");
					return;
				}

				font = Font.createFont(Font.TRUETYPE_FONT, f).deriveFont(102f);
			} catch (Exception e) {
				System.out.println("Failed to initialize font");
				e.printStackTrace();
			}
		}

		public StageNamePainter(String str) {
			BufferedImage result = font != null && str.length() != 0f ? generateImage(str) : null;
			if (result != null)
				img = MainBCU.builder.build(result);
			else
				img = null;
		}

		private BufferedImage generateBufferedImage(String message) {
			return generateBufferedImage(message, message, new Color(255, 245, 0), new Color(236, 156, 0));
		}

		/**
		 * @param sizeRef text that decides the height of the image, so a part of a text has the same height as the full text
		 * @param top     color of the upper part of the letters
		 * @param bottom  color of the lower part of the letters
		 */
		private BufferedImage generateBufferedImage(String message, String sizeRef, Color top, Color bottom) {
			if(valid(message)) {
				AffineTransform affine = new AffineTransform();

				FontRenderContext frc = new FontRenderContext(affine, true, false);

				float w = generateWidth(message, frc);
				float[] h = generateHeight(sizeRef, frc, affine);

				BufferedImage img = new BufferedImage((int) (w + strokeWidth * 2 + xGap * 2), (int) (h[0] + h[1] + strokeWidth * 2 + yGap * 2), BufferedImage.TYPE_INT_ARGB_PRE);
				FG2D g = new FG2D(img.getGraphics());

				g.setRenderingHint(3, 2);
				g.enableAntialiasing();

				float pad = 0f;

				for(int i = 0; i < message.length(); i++) {
					String str = Character.toString(message.charAt(i));

					if(str.equals(" ")) {
						pad += space;
						continue;
					}

					Shape outline = font.createGlyphVector(frc, str).getGlyphOutline(0);

					float[] offset = decideOffset(pad, h[0] + h[1], h[1]);
					float left = getLeftPoint(outline.getPathIterator(affine));

					offset[0] -= left - strokeWidth - xGap;
					offset[1] += strokeWidth;

					Path2D path = generatePath2D(offset, outline.getPathIterator(affine));

					g.drawFontOutline(path, strokeWidth * 2);

					pad += generateLetterWidth(str, frc) + 4;
				}

				pad = 0f;

				for(int i = 0; i < message.length(); i++) {
					String str = Character.toString(message.charAt(i));

					if(str.equals(" ")) {
						pad += space;
						continue;
					}

					Shape outline = font.createGlyphVector(frc, str).getGlyphOutline(0);

					float[] offset = decideOffset(pad, h[0] + h[1], h[1]);
					float left = getLeftPoint(outline.getPathIterator(affine));

					offset[0] -= left - strokeWidth - xGap;
					offset[1] += strokeWidth + 1;

					Path2D path = generatePath2D(offset, outline.getPathIterator(affine));

					g.setGradient(0, 0, 0, (int) offset[1], top, bottom);
					g.fillPath2D(path);

					pad += generateLetterWidth(str, frc) + 4;
				}

				return img;
			} else {
				System.out.println(message + " contains invalid characters: " + getInvalids(message));
				return null;
			}
		}

		private static float infoScale = -1f;

		//@return the text without the characters which the font can't display
		public String sanitize(String message) {
			if (font == null)
				return "";

			StringBuilder res = new StringBuilder();

			for (int i = 0; i < message.length(); i++) {
				char c = message.charAt(i);

				if (c == ' ' || font.canDisplay(c))
					res.append(c);
			}

			return res.toString();
		}


		//@return scale which makes the letters of generateInfoImage

		public float getInfoScale() {
			if (font == null)
				return 0f;

			if (infoScale < 0f) {
				FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, false);
				float cap = (float) font.createGlyphVector(frc, "H").getVisualBounds().getHeight();

				infoScale = 42f * 1.125f / (cap + strokeWidth * 2 + yGap * 2);
			}

			return infoScale;
		}

		/**
		 * generates the image of a text
		 * @param message the text to draw, has to be sanitized
		 * @param full    the text which decides the height of the image, for typewriter text it is the whole text
		 * @param color   fill color of the letters as 0xRRGGBB
		 */
		public FakeImage generateInfoImage(String message, String full, int color) {
			if (font == null || message.isEmpty())
				return null;

			try {
				Color fill = new Color(color);
				BufferedImage img = generateBufferedImage(message, full, fill, fill);

				return img == null ? null : MainBCU.builder.build(img);
			} catch (Exception e) {
				e.printStackTrace();

				return null;
			}
		}

		// logical font of java, which falls back to other system fonts for missing characters
		private static final Font defaultFont = new Font(Font.DIALOG, Font.BOLD, 102);
		private static float defaultScale = -1f;

		//@return scale which makes the letters of generateDefaultImage as big as the ones of generateInfoImage
		public float getDefaultScale() {
			if (defaultScale < 0f) {
				FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, false);
				float cap = (float) defaultFont.createGlyphVector(frc, "H").getVisualBounds().getHeight();

				defaultScale = 42f * 1.125f / (cap + strokeWidth * 2 + yGap * 2);
			}

			return defaultScale;
		}

		/**
		 * same as {@link #generateInfoImage}, but with the default font. The text is laid out as a whole, so
		 * symbols made of two chars and scripts which join their letters are kept intact
		 */
		public FakeImage generateDefaultImage(String message, String full, int color) {
			if (message.isEmpty())
				return null;

			try {
				FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, false);
				Shape text = new TextLayout(message, defaultFont, frc).getOutline(null);
				Rectangle2D bounds = text.getBounds2D();
				Rectangle2D fullBounds = new TextLayout(full, defaultFont, frc).getOutline(null).getBounds2D();

				int w = (int) Math.ceil(bounds.getWidth() + strokeWidth * 2 + xGap * 2);
				int h = (int) Math.ceil(fullBounds.getHeight() + strokeWidth * 2 + yGap * 2);

				BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
				FG2D g = new FG2D(img.getGraphics());

				g.setRenderingHint(3, 2);
				g.enableAntialiasing();

				AffineTransform move = AffineTransform.getTranslateInstance(strokeWidth + xGap - bounds.getX(), strokeWidth + yGap - fullBounds.getY());
				Path2D path = new Path2D.Float(text, move);
				Color fill = new Color(color);

				g.drawFontOutline(path, strokeWidth * 2);
				g.setGradient(0, 0, 0, h, fill, fill);
				g.fillPath2D(path);

				return MainBCU.builder.build(img);
			} catch (Exception e) {
				e.printStackTrace();

				return null;
			}
		}

		public BufferedImage generateImage(String message) {
			try {
				BufferedImage img = generateBufferedImage(message);

				if(img == null)
					return null;

				BufferedImage real = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB_PRE);
				FG2D g = new FG2D(real.getGraphics());

				g.setRenderingHint(3, 1);
				g.enableAntialiasing();
				float ratio = 42f / img.getHeight();

				BufferedImage scaled = new BufferedImage((int) (img.getWidth() * ratio), 42, BufferedImage.TYPE_INT_ARGB_PRE);
				FG2D sg = new FG2D(scaled.getGraphics());

				sg.setRenderingHint(3, 1);
				sg.enableAntialiasing();

				sg.drawImage(MainBCU.builder.build(img), 0, 0, scaled.getWidth(), scaled.getHeight());

				if(scaled.getWidth() > 228)
					ratio = 228f / scaled.getWidth();
				else
					ratio = 1f;

				g.drawImage(MainBCU.builder.build(scaled), 3, 2, scaled.getWidth() * ratio, scaled.getHeight());
				return real;
			} catch (Exception e) {
				System.out.println("Failed to generate display name for " + message);
				e.printStackTrace();
			}
			return null;
		}

		public ArrayList<String> getInvalids(String message) {
			ArrayList<String> res = new ArrayList<>();

			for(int i = 0; i < message.length(); i++) {
				String str = Character.toString(message.charAt(i));

				if(str.equals(" "))
					continue;

				if(!font.canDisplay(message.charAt(i)))
					res.add(str);
			}

			return res;
		}

		private boolean valid(String message) {
			for(int i = 0; i < message.length(); i++) {
				if(message.charAt(i) == ' ')
					continue;

				if(!font.canDisplay(message.charAt(i)))
					return false;
			}

			return true;
		}

		private float[] getAscendDescend(PathIterator path) {
			float[] d = new float[6];

			float descend = 0;
			float ascend = 0;

			while(!path.isDone()) {
				path.currentSegment(d);

				descend = Math.min(d[1] * -1f, descend);
				ascend = Math.max(d[1] * -1f, ascend);

				if(!path.isDone())
					path.next();
			}

			return new float[] {ascend, descend};
		}

		private float generateWidth(String message, FontRenderContext frc) {
			float w = 0f;

			for(int i = 0; i < message.length(); i++) {
				String str = Character.toString(message.charAt(i));

				if(str.equals(" ")) {
					w += space;
					continue;
				}

				GlyphVector glyph = font.createGlyphVector(frc, str);

				w = (int) (w + glyph.getVisualBounds().getWidth() + 4);
			}

			return w - 4;
		}

		private float[] generateHeight(String message, FontRenderContext frc, AffineTransform aff) {
			GlyphVector glyph = font.createGlyphVector(frc, message);

			float[] res = new float[2];

			for(int i = 0; i < message.length(); i++) {
				Shape outline = glyph.getGlyphOutline(i);

				PathIterator path = outline.getPathIterator(aff);

				float[] result = getAscendDescend(path);

				res[0] = Math.max(res[0], result[0]);
				res[1] = Math.min(res[1], result[1]);
			}

			res[1] *= -1.0f;

			return res;
		}

		private float[] decideOffset(float padding, float h, float base) {
			return new float[] {padding, h - base};
		}

		private float generateLetterWidth(String str, FontRenderContext frc) {
			GlyphVector glyph = font.createGlyphVector(frc, str);

			return (float) glyph.getVisualBounds().getWidth();
		}

		private float getLeftPoint(PathIterator path) {
			float res = Float.MAX_VALUE;

			float[] d = new float[6];

			while(!path.isDone()) {
				path.currentSegment(d);

				res = Math.min(res, d[0]);

				if(!path.isDone())
					path.next();
			}

			return res;
		}

		private Path2D generatePath2D(float[] offset, PathIterator path) {
			Path2D path2D = new Path2D.Float();

			float[] d = new float[6];

			while(!path.isDone()) {
				switch (path.currentSegment(d)) {
					case PathIterator.SEG_MOVETO:
						path2D.moveTo(d[0] + offset[0], d[1] + offset[1]);
						break;
					case PathIterator.SEG_LINETO:
						path2D.lineTo(d[0] + offset[0], d[1] + offset[1]);
						break;
					case PathIterator.SEG_QUADTO:
						path2D.quadTo(d[0] + offset[0], d[1] + offset[1], d[2] + offset[0], d[3] + offset[1]);
						break;
					case PathIterator.SEG_CUBICTO:
						path2D.curveTo(d[0] + offset[0], d[1] + offset[1], d[2] + offset[0], d[3] + offset[1], d[4] + offset[0], d[5] + offset[1]);
						break;
					case PathIterator.SEG_CLOSE:
						path2D.closePath();
						break;
				}

				if(!path.isDone())
					path.next();
			}

			return path2D;
		}
	}

	interface OuterBox extends RetFunc {

		int getSpeed();

	}

	default void click(Point p, int button) {
		getPainter().click(p, button);
	}

	default void drag(Point p, int button) {
		getPainter().drag(p, button);
	}

	int getHeight();

	BBPainter getPainter();

	int getWidth();

	void paint();

	default void press(Point p) {
		getPainter().press(p);
	}

	default void release() {
		getPainter().release();
	}

	void reset();

	default void wheeled(Point p, int ind) {
		getPainter().wheeled(p, ind);
	}

	void releaseData();
}
