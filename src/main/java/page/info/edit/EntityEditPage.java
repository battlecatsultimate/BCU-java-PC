package page.info.edit;

import common.CommonStatic;
import common.battle.Basis;
import common.battle.BasisSet;
import common.battle.data.AtkDataModel;
import common.battle.data.CustomEntity;
import common.battle.data.MaskEntity;
import common.pack.Identifier;
import common.pack.IndexContainer.Indexable;
import common.pack.PackData;
import common.pack.UserProfile;
import common.util.Animable;
import common.util.Data;
import common.util.anim.AnimCE;
import common.util.anim.AnimU;
import common.util.anim.AnimU.UType;
import common.util.lang.Editors;
import common.util.pack.Background;
import common.util.pack.Soul;
import common.util.stage.Music;
import common.util.unit.AbEnemy;
import common.util.unit.Enemy;
import common.util.unit.Form;
import common.util.unit.Unit;
import main.Opts;
import page.*;
import page.anim.DIYViewPage;
import page.info.edit.SwingEditor.EditCtrl;
import page.info.edit.SwingEditor.IdEditor;
import page.info.filter.AbEnemyFindPage;
import page.info.filter.EnemyFindPage;
import page.info.filter.UnitFindPage;
import page.support.ListJtfPolicy;
import page.support.ReorderList;
import page.support.ReorderListener;
import page.view.BGViewPage;
import page.view.EnemyViewPage;
import page.view.MusicPage;
import page.view.UnitViewPage;

import javax.swing.*;
import java.util.*;

import static common.util.Data.*;

public abstract class EntityEditPage extends Page implements SwingEditor.EditCtrl.Supplier {

    private static final long serialVersionUID = 1L;

    private final JBTN back = new JBTN(0, "back");

    private final JL lhp = new JL(MainLocale.INFO, "HP");
    private final JL lhb = new JL(MainLocale.INFO, "hb");
    private final JL lsp = new JL(MainLocale.INFO, "speed");
    private final JL lra = new JL(MainLocale.INFO, "range");
    private final JL lwd = new JL(MainLocale.INFO, "width");
    private final JL ltb = new JL(MainLocale.INFO, "TBA");
    private final JL lbs = new JL(MainLocale.INFO, "tbase");
    private final JL ltp = new JL(MainLocale.INFO, "type");
    private final JL lct = new JL(MainLocale.INFO, "count");
    private final JL ldps = new JL(MainLocale.INFO, "DPS");
    private final JL lwp = new JL(MainLocale.INFO, "will");
    private final JL lli = new JL(MainLocale.INFO, "minpos");
    private final JL cdps = new JL();
    private final JTF fhp = new JTF();
    private final JTF fhb = new JTF();
    private final JTF fsp = new JTF();
    private final JTF fra = new JTF();
    private final JTF fwd = new JTF();
    private final JTF ftb = new JTF();
    private final JTF fbs = new JTF();
    private final JTF ftp = new JTF();
    private final JTF fct = new JTF();
    private final JTF fwp = new JTF();
    protected final JTF fli = new JTF();
    private final ReorderList<String> jli = new ReorderList<>();
    private final JScrollPane jspi = new JScrollPane(jli);
    private final JBTN add = new JBTN(MainLocale.PAGE, "add");
    private final JBTN rem = new JBTN(MainLocale.PAGE, "rem");
    private final JBTN copy = new JBTN(MainLocale.PAGE, "copy");
    private final JBTN link = new JBTN(MainLocale.PAGE, "link");
    private final JTG comm = new JTG(MainLocale.INFO, "common");
    private final JComboBox<String> jcbst = new JComboBox<>(); // attack set selection
    private final JTF jtsw = new JTF(); // weight of the attack set
    private final JTG seqt = new JTG(MainLocale.PAGE, "atkseq"); // use attack sets in order
    private int curSet = 0;
    private boolean setBusy = false;
    private final JTF atkn = new JTF();
    private final JL lpst = new JL(MainLocale.INFO, "postaa");
    private final JL vpst = new JL();
    private final JL litv = new JL(MainLocale.INFO, "atkf");
    private final JL lrev = new JL(MainLocale.INFO, "post-HB");
    private final JL lres = new JL(MainLocale.INFO, "post-death");
    private final JL vrev = new JL();
    private final JL vres = new JL();
    private final JL vitv = new JL();
    private final JComboBox<AnimCE> jcba = new JComboBox<>();
    private final JComboBox<Soul> jcbs = new JComboBox<>();
    private final JComboBox<Music> jcbh = new JComboBox<>();
    private boolean soundChanging = false;
    private final JTG hbbo = new JTG(MainLocale.INFO, "kbbounce");
    private final JTG bobo = new JTG(MainLocale.INFO, "bossbounce");
    private final ListJtfPolicy ljp = new ListJtfPolicy();
    private final AtkEditTable aet;
    private final ProcTable.MainProcTable mpt;
    private final JScrollPane jspm;
    private final CustomEntity ce;
    private final String pack;

    private final ProcTable.AtkProcTable apt;
    private final JScrollPane jsp;

    private boolean changing = false;
    private EnemyFindPage efp;
    private UnitFindPage ufp;

    private SupPage<? extends Indexable<?, ?>> sup;
    private IdEditor<?> editor;

    protected final boolean editable;
    protected final Basis bas = BasisSet.current();
    protected final ArrayList<AtkDataModel> extra = new ArrayList<>();

    public EntityEditPage(Page p, String pac, CustomEntity e, boolean edit, boolean isEnemy) {
        super(p);
        Editors.setEditorSupplier(new EditCtrl(isEnemy, this));
        pack = pac;
        ce = e;
        aet = new AtkEditTable(this, edit, !isEnemy);
        apt = new ProcTable.AtkProcTable(aet, edit, !isEnemy);
        aet.setProcTable(apt);
        jsp = new JScrollPane(apt);
        mpt = new ProcTable.MainProcTable(this, edit, !isEnemy);
        jspm = new JScrollPane(mpt);
        editable = edit;
        if (!editable)
            jli.setDragEnabled(false);

        assignSubPage(mpt);
    }

    @Override
    protected JButton getBackButton() {
        return back;
    }

    @Override
    public void callBack(Object o) {
        if (o instanceof int[]) {
            int[] vals = (int[]) o;
            if (vals.length == 2) {
                ce.abi = vals[0];
                ce.loop = (ce.abi & AB_GLASS) > 0 ? 1 : -1;
            }
        }
        setData(ce);
    }

    public SupPage<Music> getMusicSup(IdEditor<Music> edi) {
        editor = edi;
        SupPage<Music> ans = new MusicPage(this, pack);
        sup = ans;
        return ans;
    }

    public SupPage<Background> getBGSup(IdEditor<Background> edi) {
        editor = edi;
        SupPage<Background> ans = new BGViewPage(this, pack);
        sup = ans;
        return ans;
    }

    public SupPage<?> getEntitySup(IdEditor<?> edi) {
        editor = edi;

        PackData.UserPack p = UserProfile.getUserPack(pack);
        SupPage<?> ans;

        if ((ce.getPack() instanceof Enemy && get(toGlobal(jli.getSelectedIndex())).dire != -1)
                || (ce.getPack() instanceof Form && get(toGlobal(jli.getSelectedIndex())).dire != 1)) { // todo: verify if dire is changed later
            if (p != null) {
                ans = new AbEnemyFindPage(this, pack, p.desc.dependency.toArray(new String[0]));
            } else {
                ans = new AbEnemyFindPage(this);
            }
        } else {
            if (p != null) {
                ans = new UnitFindPage(this, pack, p.desc.dependency);
            } else {
                ans = new UnitFindPage(this);
            }
        }

        sup = ans;

        return ans;
    }

    public java.util.List<common.util.unit.Trait> getTraitChoices() {
        java.util.List<common.util.unit.Trait> bc = UserProfile.getBCData().traits.getList();
        java.util.List<common.util.unit.Trait> ans = new java.util.ArrayList<>(bc.subList(common.util.Data.TRAIT_RED, common.util.Data.TRAIT_EVA));
        ans.addAll(bc.subList(common.util.Data.TRAIT_BARON, common.util.Data.TRAIT_VILLAIN + 1));

        PackData.UserPack p = UserProfile.getUserPack(pack);
        if (p != null) {
            ans.addAll(p.traits.getList());
            for (PackData.UserPack dep : UserProfile.getUserPacks())
                if (p.desc.dependency.contains(dep.desc.id))
                    ans.addAll(dep.traits.getList());
        }
        return ans;
    }

    public SupPage<?> getUnitSup(IdEditor<?> edi) {
        editor = edi;

        PackData.UserPack p = UserProfile.getUserPack(pack);
        SupPage<?> ans;

        if (p != null) {
            ans = new UnitFindPage(this, pack, p.desc.dependency);
        } else {
            ans = new UnitFindPage(this);
        }

        sup = ans;

        return ans;
    }

    protected double getAtk() {
        return 1;
    }

    protected double getLvAtk() {
        return 1;
    }

    protected double getDef() {
        return 1;
    }

    protected abstract void getInput(JTF jtf, int[] v);

    protected void ini() {
        set(lhp);
        set(lhb);
        set(lsp);
        set(lwd);
        set(lra);
        set(ltb);
        set(lbs);
        set(ltp);
        set(lct);
        set(fhp);
        set(fhb);
        set(fsp);
        set(fwd);
        set(fra);
        set(ftb);
        set(fbs);
        set(ftp);
        set(fct);
        set(lwp);
        set(fwp);
        set(ldps);
        set(cdps);
        set(lli);
        set(fli);
        ljp.end();
        add(jspi);
        add(aet);
        add(jspm);
        add(add);
        add(rem);
        add(copy);
        add(link);
        add(back);
        set(atkn);
        set(jtsw);
        add(jcbst);
        add(seqt);
        //TODO place the tooltips somewhere else
        jtsw.setToolTipText("<html>Weight of the selected attack set.<br>a weight of 0 means the attack set is never used.</html>");
        seqt.setToolTipText("<html>If enabled, the attack sets are used in order and the weight is the amount of times a set is used.</html>");
        jcbst.setToolTipText("Attack set which is edited. Each attack set uses its own attack animation, additional attack animations can be added in the animation editor.");
        set(lpst);
        set(vpst);
        set(litv);
        set(vitv);
        set(lrev);
        set(lres);
        set(vrev);
        set(vres);
        add(comm);
        add(jcbs);
        add(jcbh);
        add(hbbo);
        add(bobo);
        Vector<Soul> vec = new Vector<>();
        vec.add(null);
        vec.addAll(UserProfile.getAll(pack, Soul.class));
        jcbs.setModel(new DefaultComboBoxModel<>(vec));
        Vector<Music> sounds = new Vector<>();
        sounds.add(null);
        sounds.addAll(UserProfile.getAll(pack, Music.class));
        jcbh.setModel(new DefaultComboBoxModel<>(sounds));
        jcbh.setRenderer((list, music, index, isSelected, cellHasFocus) -> {
            JLabel label = (JLabel) new DefaultListCellRenderer().getListCellRendererComponent(list, music, index, isSelected, cellHasFocus);

            if (music == null) {
                label.setText(Page.get(MainLocale.PAGE, "default"));
            } else if (music.getID() != null) {
                String text = Data.trio(music.getID().id) + ".ogg";
                String name = music.getName();

                if (!name.isEmpty())
                    text += " - " + name;

                label.setText(text);
            }

            return label;
        });
        if (editable) {
            add(jcba);
            Vector<AnimCE> vda = new Vector<>();
            AnimCE ac = ((AnimCE) ce.getPack().anim);
            if (ac != null && !ac.inPool())
                vda.add(ac);
            vda.addAll(AnimCE.map().values());
            if (ac == null)
                ce.getPack().anim = vda.get(0);
            jcba.setModel(new DefaultComboBoxModel<>(vda));
        }
        setFocusTraversalPolicy(ljp);
        setFocusCycleRoot(true);
        addListeners();
        atkn.setToolTipText("<html>"
                + "use name \"revenge\" for attack during HB animation<br>"
                + "use name \"resurrection\" for attack during death animation<br>"
                + "use name \"counterattack\" for a more customizable counterattack (Needs Counter proc parameters still)<br>"
                + "use name \"burrow\" for attack during burrow down animation<br>"
                + "use name \"resurface\" for attack during burrow up animation<br>"
                + "use name \"revive\" for attack during reviving<br>"
                + "use name \"sacrifice\" for attack on self destruct<br>"
                + "use name \"aura\" for attack repeating while alive (pre is the interval)</html>");
        ftp.setToolTipText("<html>"
                + "+1 for normal attack<br>"
                + "+2 to attack kb<br>"
                + "+4 to attack underground<br>"
                + "+8 to attack corpse<br>"
                + "+16 to attack soul<br>"
                + "+32 to attack ghost<br>"
                + "+64 to attack entities that can revive others<br>"
                + "+128 to attack enter animations</html>");
        fwp.setToolTipText("<html>The amount of slots this entity will take of the limit when spawned</html>");

        add.setEnabled(editable);
        rem.setEnabled(editable);
        copy.setEnabled(editable);
        link.setEnabled(editable);
        atkn.setEnabled(editable);
        comm.setEnabled(editable);
        jcbs.setEnabled(editable);
        jcbh.setEnabled(editable);
        hbbo.setEnabled(editable);
        bobo.setEnabled(editable);

        add(jsp);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    protected void renew() {
        MaskEntity me = null;
        if (efp != null && efp.getSelected() != null)
            me = efp.getSelected().de;
        else if (ufp != null && ufp.getForm() != null)
            me = ufp.getForm().du;
        if (me != null) {
            Set<AbEnemy> enemies = me.getEnemySummon();
            PackData.UserPack cur = UserProfile.getUserPack(pack);
            if (cur == null)
                return;
            for (AbEnemy s : enemies) {
                String sp = s.getID().pack;
                if (!sp.equals(Identifier.DEF) && !sp.equals(pack) && !cur.desc.dependency.contains(sp)) {
                    Opts.pop("The selected entity summons enemy " + s.getID() + ", which is not part of pack's parents", "incompatible enemy");
                    return;
                }
            }
            Set<Unit> units = me.getUnitSummon();
            for (Unit s : units) {
                String sp = s.getID().pack;
                if (!sp.equals(Identifier.DEF) && !sp.equals(pack) && !cur.desc.dependency.contains(sp)) {
                    Opts.pop("The selected summons unit " + s.getID() + ", which is not part of pack's parents", "incompatible unit");
                    return;
                }
            }
            if (!Opts.conf("do you want to overwrite stats? This operation cannot be undone"))
                return;
            ce.importData(me);
            setData(ce);
        }

        if (sup != null && editor != null) {
            if (sup.getSelected() != null) {
                Identifier val = sup.getSelected().getID();
                editor.callback(val);
            }
        }

        sup = null;
        editor = null;
        efp = null;
        ufp = null;
    }

    @Override
    protected void resized(int x, int y) {
        setSize(x, y);
        set(back, x, y, 0, 0, 200, 50);
        set(lhp, x, y, 50, 100, 100, 50);
        set(fhp, x, y, 150, 100, 200, 50);
        set(lhb, x, y, 50, 150, 100, 50);
        set(fhb, x, y, 150, 150, 200, 50);
        set(lsp, x, y, 50, 200, 100, 50);
        set(fsp, x, y, 150, 200, 200, 50);
        set(lwp, x, y, 50, 250, 100, 50);
        set(fwp, x, y, 150, 250, 200, 50);
        set(lwd, x, y, 50, 300, 100, 50);
        set(fwd, x, y, 150, 300, 200, 50);

        set(jspm, x, y, 1850, 100, 350, 900);
        mpt.componentResized(x, y);

        set(jcbst, x, y, 350, 100, 140, 50); // attack set selection
        set(jtsw, x, y, 490, 100, 70, 50); // attack set weight
        set(seqt, x, y, 560, 100, 90, 50); // attack sets sequence toggle
        set(jspi, x, y, 350, 150, 300, 250); //atk list
        set(add, x, y, 350, 450, 150, 50);
        set(rem, x, y, 500, 450, 150, 50);
        set(copy, x, y, 350, 500, 150, 50);
        set(link, x, y, 500, 500, 150, 50);
        set(comm, x, y, 350, 550, 300, 50);
        set(atkn, x, y, 350, 600, 300, 50);
        set(jcbh, x, y, 350, 400, 300, 50); // custom hitsound list

        set(lra, x, y, 50, 400, 100, 50);
        set(fra, x, y, 150, 400, 200, 50);
        set(ltb, x, y, 50, 450, 100, 50);
        set(ftb, x, y, 150, 450, 200, 50);
        set(lbs, x, y, 50, 500, 100, 50);
        set(fbs, x, y, 150, 500, 200, 50);
        set(ltp, x, y, 50, 550, 100, 50);
        set(ftp, x, y, 150, 550, 200, 50);
        set(lct, x, y, 50, 600, 100, 50);
        set(fct, x, y, 150, 600, 200, 50);

        set(aet, x, y, 650, 100, 400, 500);

        set(ldps, x, y, 650, 600, 200, 50);
        set(cdps, x, y, 850, 600, 200, 50);
        set(lpst, x, y, 650, 650, 200, 50);
        set(vpst, x, y, 850, 650, 200, 50);
        set(litv, x, y, 650, 700, 200, 50);
        set(vitv, x, y, 850, 700, 200, 50);
        set(jcba, x, y, 650, 750, 400, 50);
        set(lli, x, y, 1400, 1050, 200, 50);
        set(fli, x, y, 1600, 1050, 200, 50);
        set(hbbo, x, y, 50, 1200, 200, 50);
        set(bobo, x, y, 250, 1200, 200, 50);

        if (editable) {
            set(lrev, x, y, 650, 850, 200, 50);
            set(vrev, x, y, 850, 850, 200, 50);
            set(lres, x, y, 650, 900, 200, 50);
            set(vres, x, y, 850, 900, 200, 50);
            set(jcbs, x, y, 650, 950, 400, 50);
        } else {
            set(lrev, x, y, 650, 800, 200, 50);
            set(vrev, x, y, 850, 800, 200, 50);
            set(lres, x, y, 650, 850, 200, 50);
            set(vres, x, y, 850, 850, 200, 50);
            set(jcbs, x, y, 650, 900, 400, 50);
        }

        jsp.getVerticalScrollBar().setUnitIncrement(size(x, y, 50));
        jspm.getVerticalScrollBar().setUnitIncrement(size(x, y, 50));
        apt.setPreferredSize(size(x, y, 750, apt.height).toDimension());
        apt.resized(x, y);
        set(jsp, x, y, 1050, 100, 800, 900);
        jsp.revalidate();
        jspm.revalidate();
    }

    protected void set(JL jl) {
        jl.setHorizontalAlignment(SwingConstants.CENTER);
        add(jl);
    }

    protected void set(JTF jtf) {
        jtf.setEditable(editable);
        add(jtf);
        ljp.add(jtf);

        jtf.setLnr(e -> {
            input(jtf, jtf.getText().trim());
            setData(ce);
        });

    }

    protected void setData(CustomEntity data) {
        changing = true;

        fhp.setText(String.valueOf((int) (ce.hp * getDef())));
        fhb.setText(String.valueOf(ce.hb));
        fsp.setText(String.valueOf(ce.speed));
        fra.setText(String.valueOf(ce.range));
        fwd.setText(String.valueOf(ce.width));
        ftb.setText(String.valueOf(ce.tba));
        fbs.setText(String.valueOf(ce.base));
        vpst.setText(String.valueOf(ce.getPost(curSet)));
        vitv.setText(String.valueOf(ce.getItv()));
        ftp.setText(String.valueOf(ce.touch));
        fct.setText(String.valueOf(ce.loop));
        fwp.setText(String.valueOf(ce.will + 1));
        cdps.setText(String.valueOf((int) (Math.round(getLvAtk() * ce.allAtk()) * getAtk()) * 30 / ce.getItv()));

        comm.setSelected(data.common);

        if (!comm.isSelected())
            ce.updateAllProc();

        mpt.setData(ce.rep.proc);

        int animCount = ce.getPack().anim.getAtkAnimCount();

        if (curSet >= animCount)
            curSet = animCount - 1;

        if (curSet < 0)
            curSet = 0;

        if (ce.getAtkIndexes(curSet).length == 0) {
            if (editable) {
                // an attack set always needs an attack, so the list isn't empty
                AtkDataModel adm = new AtkDataModel(ce);
                adm.set = curSet;
                ce.atks = Arrays.copyOf(ce.atks, ce.atks.length + 1);
                ce.atks[ce.atks.length - 1] = adm;
            } else {
                curSet = 0;
            }
        }

        setBusy = true;
        String[] setNames = new String[animCount];
        for (int i = 0; i < animCount; i++)
            setNames[i] = "Attack " + (i + 1);
        jcbst.setModel(new DefaultComboBoxModel<>(setNames));
        jcbst.setSelectedIndex(curSet);
        jtsw.setText(String.valueOf(ce.getAtkSetWeight(curSet)));
        jtsw.setEnabled(editable);
        seqt.setSelected(ce.setSequence);
        seqt.setEnabled(editable);
        setBusy = false;

        int[][] raw = ce.rawAtkData();
        int[] setIdx = ce.getAtkIndexes(curSet);
        int pre = 0;
        int n = setIdx.length;

        extra.clear();

        for (int i = 0; i < ce.getAtkCount() + CustomEntity.SPECIAL_ATTACK_COUNT; i++) {
            AtkDataModel model = (AtkDataModel) ce.getAtkModel(ce.getAtkCount() + i);
            if (model != null) {
                n++;
                extra.add(model);
            }
        }

        if (ce.cntr != null) {
            n++;
            extra.add(ce.cntr);
        }

        String[] ints = new String[n];

        for (int k = 0; k < setIdx.length; k++) {
            int i = setIdx[k];
            ints[k] = k + 1 + " " + ce.atks[i].str;
            pre += raw[i][1];
            if (pre >= ce.getAnimLen(curSet))
                ints[k] += " (out of range)";
        }

        int ix = setIdx.length;

        for (AtkDataModel atk : extra)
            ints[ix++] = atk.str;

        int ind = jli.getSelectedIndex();

        jli.setListData(ints);

        if (ind < 0)
            ind = 0;

        if (ind >= ints.length)
            ind = ints.length - 1;

        setA(toGlobal(ind));

        jli.setSelectedIndex(ind);

        Animable<AnimU<?>, UType> ene = ce.getPack();

        if (editable)
            jcba.setSelectedItem(ene.anim);

        jcbs.setSelectedItem(Identifier.get(ce.death));

        hbbo.setSelected(ce.kbBounce);
        bobo.setSelected(ce.bossBounce);

        vrev.setText(ce.rev == null ? "x" : (KB_TIME[INT_HB] - ce.rev.pre + "f"));

        Soul s = Identifier.get(ce.death);
        vres.setText(ce.res == null ? "x" : s == null ? "-" : (s.anim.len(UType.SOUL) - ce.res.pre + "f"));

        changing = false;

        fireDimensionChanged();
    }

    protected void subListener(JBTN e, JBTN u, JBTN a, Object o) {
        PackData.UserPack p = UserProfile.getUserPack(pack);
        if (p == null)
            return;

        e.setLnr(x -> changePanel(efp = new EnemyFindPage(getThis())));
        u.setLnr(x -> changePanel(ufp = new UnitFindPage(getThis())));
        a.setLnr(x -> {
            if (editable) {
                AnimCE anim = (AnimCE) jcba.getSelectedItem();
                if (anim != null)
                    changePanel(new DIYViewPage(getThis(), anim));
            } else if (o instanceof Unit)
                changePanel(new UnitViewPage(getThis(), (Unit) o));
            else if (o instanceof Enemy)
                changePanel(new EnemyViewPage(getThis(), (Enemy) o));
        });

        e.setEnabled(editable);
        u.setEnabled(editable);
    }

    private void addListeners() {

        back.setLnr(e -> changePanel(getFront()));

        comm.setLnr(e -> {
            ce.common = comm.isSelected();
            setData(ce);
        });

        jcbst.addActionListener(e -> {
            if (setBusy || changing)
                return;

            int set = jcbst.getSelectedIndex();

            if (set < 0 || set == curSet)
                return;

            curSet = set;
            changing = true;
            setData(ce);
            jli.setSelectedIndex(0);
            setA(toGlobal(0));
            changing = false;
        });

        seqt.setLnr(e -> {
            if (setBusy || changing)
                return;

            ce.setSequence = seqt.isSelected();
        });

        jli.addListSelectionListener(e -> {
            if (changing || jli.getValueIsAdjusting())
                return;
            changing = true;
            if (jli.getSelectedIndex() == -1)
                jli.setSelectedIndex(0);
            setA(toGlobal(jli.getSelectedIndex()));
            changing = false;
        });

        jli.list = new ReorderListener<String>() {

            @Override
            public void reordered(int ori, int fin) {
                int[] setIdx = ce.getAtkIndexes(curSet);

                if (ori < setIdx.length) {
                    if (fin >= setIdx.length)
                        fin = setIdx.length - 1;
                    List<AtkDataModel> l = new ArrayList<>();
                    Collections.addAll(l, ce.atks);
                    l.add(setIdx[fin], l.remove(setIdx[ori]));
                    ce.atks = l.toArray(new AtkDataModel[0]);
                }
                setData(ce);
                changing = false;
            }

            @Override
            public void reordering() {
                changing = true;
            }

        };

        add.setLnr(e -> {
            changing = true;
            int n = ce.atks.length;
            int[] setIdx = ce.getAtkIndexes(curSet);
            int sel = jli.getSelectedIndex();
            // the new attack is placed after the selected attack, and belongs to the selected attack set
            int ind = setIdx[Math.max(0, Math.min(sel, setIdx.length - 1))];
            AtkDataModel[] datas = new AtkDataModel[n + 1];
            System.arraycopy(ce.atks, 0, datas, 0, ind + 1);
            ind++;
            datas[ind] = new AtkDataModel(ce);
            datas[ind].set = curSet;
            System.arraycopy(ce.atks, ind, datas, ind + 1, n - ind);
            ce.atks = datas;
            setData(ce);
            jli.setSelectedIndex(toDisplay(ind));
            setA(ind);
            changing = false;
        });

        rem.setLnr(e -> remAtk(toGlobal(jli.getSelectedIndex())));

        copy.setLnr(e -> {
            changing = true;
            int n = ce.atks.length;
            int ind = toGlobal(jli.getSelectedIndex());
            ce.atks = Arrays.copyOf(ce.atks, n + 1);
            ce.atks[n] = ce.atks[ind].clone();
            setData(ce);
            jli.setSelectedIndex(toDisplay(n));
            setA(n);
            changing = false;
        });

        link.setLnr(e -> {
            changing = true;
            int n = ce.atks.length;
            int ind = toGlobal(jli.getSelectedIndex());
            ce.atks = Arrays.copyOf(ce.atks, n + 1);
            ce.atks[n] = ce.atks[ind];
            setData(ce);
            jli.setSelectedIndex(toDisplay(n));
            setA(n);
            changing = false;
        });

        jcba.addActionListener(arg0 -> {
            if (changing)
                return;
            ce.getPack().anim = (AnimCE) jcba.getSelectedItem();
            setData(ce);

        });

        jcbh.addActionListener(arg0 -> {
            if (soundChanging || aet.adm == null)
                return;

            Music m = (Music) jcbh.getSelectedItem();

            aet.adm.sound = m == null ? null : m.getID();
        });

        jcbs.addActionListener(arg0 -> {
            if (changing)
                return;

            Soul s = (Soul) jcbs.getSelectedItem();

            ce.death = s == null ? null : s.getID();
            setData(ce);
        });

        hbbo.addActionListener(arg0 -> {
            if (changing)
                return;

            ce.kbBounce = hbbo.isSelected();
        });

        bobo.addActionListener(arg0 -> {
            if (changing)
                return;

            ce.bossBounce = bobo.isSelected();
        });
    }

    private int toGlobal(int display) {
        int[] idx = ce.getAtkIndexes(curSet);

        return display < idx.length ? idx[Math.max(0, display)] : ce.atks.length + display - idx.length;
    }

    private int toDisplay(int global) {
        int[] idx = ce.getAtkIndexes(curSet);

        if (global >= ce.atks.length)
            return idx.length + global - ce.atks.length;

        for (int i = 0; i < idx.length; i++)
            if (idx[i] == global)
                return i;

        return 0;
    }

    private AtkDataModel get(int ind) {
        if (ind < ce.atks.length)
            return ce.atks[ind];
        else
            return extra.get(ind - ce.atks.length);
    }

    protected void input(JTF jtf, String text) {

        if (jtf == atkn) {
            AtkDataModel adm = aet.adm;

            if (adm == null || adm.str.equals(text))
                return;

            text = ce.getAvailable(text);

            adm.str = text;

            if (text.equals("revenge")) {
                remAtk(adm);
                ce.rev = adm;
            }

            if (text.equals("resurrection")) {
                remAtk(adm);
                ce.res = adm;
            }

            if (text.equals("counterattack")) {
                remAtk(adm);
                ce.cntr = adm;
            }

            if (text.equals("burrow")) {
                remAtk(adm);
                ce.bur = adm;
            }

            if (text.equals("resurface")) {
                remAtk(adm);
                ce.resu = adm;
            }

            if (text.equals("revive")) {
                remAtk(adm);
                ce.revi = adm;
            }

            if (text.equals("aura")) {
                remAtk(adm);
                ce.aura = adm;
            }

            if (text.equals("sacrifice")) {
                remAtk(adm);
                adm.pre = 1;
                ce.glas = adm;
            }

            return;
        }

        if (!text.isEmpty()) {
            int[] v = CommonStatic.parseIntsN(text);
            if (v.length > 0) {
                if (jtf == fhp) {
                    v[0] = (int) (v[0] / getDef());
                    if (v[0] <= 0)
                        v[0] = 1;
                    ce.hp = v[0];
                }
                if (jtf == fhb) {
                    if (v[0] <= 0)
                        v[0] = 1;
                    ce.hb = v[0];
                }
                if (jtf == fsp) {
                    ce.speed = Math.max(0, v[0]);
                }
                if (jtf == fra) {
                    if (v[0] <= 0)
                        v[0] = 1;
                    ce.range = v[0];
                }
                if (jtf == fwd) {
                    if (v[0] <= 0)
                        v[0] = 1;
                    ce.width = v[0];
                }
                if (jtf == ftb) {
                    ce.tba = v[0];
                }
                if (jtf == fbs) {
                    if (v[0] < 0)
                        v[0] = 0;
                    ce.base = v[0];
                }
                if (jtf == ftp) {
                    if (v[0] < 1)
                        v[0] = 1;
                    ce.touch = v[0];
                }
                if (jtf == fct) {
                    if (v[0] < -1)
                        v[0] = -1;
                    ce.loop = v[0];
                }
                if (jtf == jtsw) {
                    int[] weights = new int[Math.max(ce.getAtkSetCount(), curSet + 1)];
                    for (int i = 0; i < weights.length; i++)
                        weights[i] = ce.getAtkSetWeight(i);
                    weights[curSet] = Math.max(0, v[0]);
                    ce.setWeights = weights;
                }
                if (jtf == fwp) {
                    if (v[0] < 0)
                        v[0] = 0;
                    if (v[0] > 50)
                        v[0] = 50;
                    ce.will = v[0] - 1;
                }
                getInput(jtf, v);
            }
        }
        setData(ce);
    }

    private void remAtk(AtkDataModel adm) {
        for (int i = 0; i < ce.atks.length; i++)
            if (ce.atks[i] == adm)
                remAtk(i);
    }

    private void remAtk(int ind) {
        changing = true;
        int disp = toDisplay(ind);
        int n = ce.atks.length;
        if (ind >= n) {
            AtkDataModel rematk = extra.remove(ind - n);
            switch (rematk.str) {
                case "revenge":
                    ce.rev = null;
                    break;
                case "resurrection":
                    ce.res = null;
                    break;
                case "counterattack":
                    ce.cntr = null;
                    break;
                case "burrow":
                    ce.bur = null;
                    break;
                case "revive":
                    ce.revi = null;
                    break;
                case "sacrifice":
                    ce.glas = null;
                    break;
                case "aura":
                    ce.aura = null;
                    break;
                default:
                    ce.resu = null;
                    break;
            }
        } else if (n > 1) {
            AtkDataModel[] datas = new AtkDataModel[n - 1];
            if (ind >= 0)
                System.arraycopy(ce.atks, 0, datas, 0, ind);
            if (n - (ind + 1) >= 0)
                System.arraycopy(ce.atks, ind + 1, datas, ind + 1 - 1, n - (ind + 1));
            ce.atks = datas;
        }
        setData(ce);
        disp--;
        if (disp < 0)
            disp = 0;
        if (disp >= jli.getModel().getSize())
            disp = jli.getModel().getSize() - 1;
        jli.setSelectedIndex(disp);
        setA(toGlobal(disp));
        changing = false;
    }

    private void setA(int ind) {
        AtkDataModel adm = get(ind);
        assert adm != null;
        link.setEnabled(editable && ind < ce.atks.length);
        copy.setEnabled(editable && ind < ce.atks.length);
        atkn.setEnabled(editable && ind < ce.atks.length);
        atkn.setText(adm.str);
        aet.setData(adm, getAtk(), getLvAtk());
        soundChanging = true;
        jcbh.setSelectedItem(adm.sound == null ? null : Identifier.get(adm.sound));
        soundChanging = false;
        rem.setEnabled(editable && (ce.getAtkIndexes(curSet).length > 1 || ind >= ce.atks.length));
    }

}
