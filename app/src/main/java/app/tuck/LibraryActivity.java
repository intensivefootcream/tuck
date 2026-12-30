package app.tuck;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.util.LruCache;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.text.Collator;

public final class LibraryActivity extends Activity {
    private static final int FILL=-1, WRAP=-2;
    private static final String PIN="app.tuck.FOLDER";
    private SharedPreferences prefs;
    private int bg, ink, soft, panel, accent, onAccent;
    private boolean dark, ready, registered;
    private int tab, serial, columns, savedIndex, savedOffset;
    private String folder, query="";
    private TextView title, info, menu, close, hint;
    private TextView[] tabs=new TextView[3];
    private LinearLayout strip;
    private GridView grid;
    private EditText search;
    private final ExecutorService scanner=Executors.newSingleThreadExecutor();
    private final ExecutorService icons=Executors.newFixedThreadPool(2);
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(12*1024*1024){
        protected int sizeOf(String key,Bitmap image){return image.getByteCount();}
    };
    private final List<Entry> all=new ArrayList<>(), shown=new ArrayList<>();
    private final Map<String,List<Entry>> groups=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final List<String> names=new ArrayList<>();
    private final Adapter adapter=new Adapter();
    private final Runnable rescan=this::scan;
    private final BroadcastReceiver changes=new BroadcastReceiver(){
        public void onReceive(Context context,Intent intent){
            ui.removeCallbacks(rescan);
            ui.postDelayed(rescan,250);
        }
    };
    private static final class Entry {
        final ResolveInfo resolve;
        final ComponentName component;
        final String pkg,label,automatic,terms,key,labelSearch;
        String group,groupSearch;
        long installed;
        Entry(PackageManager pm, ResolveInfo ri){
            resolve=ri;
            ActivityInfo a=ri.activityInfo;
            pkg=a.packageName;
            component=new ComponentName(pkg,a.name);
            CharSequence l=ri.loadLabel(pm);
            label=l==null?pkg:l.toString().trim();
            automatic=Sorter.guess(pkg,label,a.applicationInfo.category);
            labelSearch=Sorter.norm(label);
            terms=labelSearch+" "+Sorter.norm(pkg);
            long changed=0;
            try {
                PackageInfo p=pm.getPackageInfo(pkg,0);
                installed=p.firstInstallTime;
                changed=p.lastUpdateTime;
            } catch(PackageManager.NameNotFoundException ignored){}
            key=component.flattenToString()+"/"+changed;
        }
    }
    private int dp(int d){return Math.round(getResources().getDisplayMetrics().density*d);}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    private LinearLayout row(boolean vertical){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL); t.setIncludeFontPadding(false);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }
    private Drawable round(int color,int r){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;
    }
    private void button(View v,int base,int r){
        StateListDrawable s=new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused},round(dark?0xff365447:0xffb7dccb,r));
        s.addState(new int[]{},round(base,r));
        v.setBackground(s);
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(0x3371b98f),null,round(Color.WHITE,r)));
        v.setFocusable(true);
    }
    private void message(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void colors(){
        int mode=prefs.getInt("theme",0);
        dark=mode==2 || (mode==0 && (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);
        bg=dark?Color.BLACK:0xfff8f9f6; ink=dark?0xfff3f6f3:0xff142e26;
        soft=dark?0xffacb9b1:0xff53675f;panel=dark?0xff191d1b:0xffe9eeea;
        accent=dark?0xffbaf3cb:0xff124337;onAccent=dark?0xff124337:Color.WHITE;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("library",MODE_PRIVATE); colors();
        if(state!=null){
            folder=state.getString("folder");tab=state.getInt("tab");
            query=state.getString("query","");savedIndex=state.getInt("first");savedOffset=state.getInt("offset");
        }else folder=readFolder(getIntent());
        Window w=getWindow();
        w.setStatusBarColor(bg);w.setNavigationBarColor(bg);
        if(!dark)w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(bg);
        if(Build.VERSION.SDK_INT>=30){
            w.setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v,i)->{
                Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(a.left,a.top,a.right,a.bottom);return i;
            });
        }
        LinearLayout body=row(true);body.setGravity(Gravity.TOP);
        body.setPadding(dp(16),dp(10),dp(16),0);
        body.setFocusableInTouchMode(true);
        root.addView(body,new FrameLayout.LayoutParams(FILL,FILL,Gravity.CENTER_HORIZONTAL));
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int available=r-l-v.getPaddingLeft()-v.getPaddingRight();
            int width=Math.min(dp(980),available);
            if(width>0 && body.getLayoutParams().width!=width){
                ViewGroup.LayoutParams p=body.getLayoutParams();p.width=width;body.setLayoutParams(p);
            }
        });
        LinearLayout header=row(false);
        title=text("Tuck",28,ink,true);title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setOnClickListener(v->{if(folder!=null)home();});
        header.addView(title,new LinearLayout.LayoutParams(0,FILL,1));
        info=text("",13,soft,false); info.setPadding(dp(6),0,dp(8),0);
        header.addView(info,lp(WRAP,FILL));
        menu=text("•••",16,ink,true);menu.setGravity(Gravity.CENTER);button(menu,panel,24);
        menu.setOnClickListener(v->{if(folder==null)options();else pin(folder);});
        header.addView(menu,lp(dp(54),dp(48)));
        body.addView(header,lp(FILL,dp(58)));
        LinearLayout field=row(false);field.setBackground(round(panel,18));field.setPadding(dp(16),0,0,0);
        ImageView lens=new ImageView(this);lens.setImageResource(android.R.drawable.ic_menu_search);
        lens.setColorFilter(soft);field.addView(lens,lp(dp(23),dp(23)));
        search=new EditText(this);search.setSingleLine();search.setTextSize(16);search.setTextColor(ink);
        search.setHintTextColor(soft);search.setHint("Search apps or folders");search.setBackground(null);
        search.setPadding(dp(9),0,0,0);search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        search.setText(query);search.setSelection(query.length());
        field.addView(search,new LinearLayout.LayoutParams(0,FILL,1));
        close=text("×",23,soft,false);close.setGravity(Gravity.CENTER);button(close,0,18);
        close.setContentDescription("Clear search");close.setOnClickListener(v->search.setText(""));
        field.addView(close,lp(dp(48),FILL));
        LinearLayout.LayoutParams fp=lp(FILL,dp(52));fp.setMargins(0,dp(10),0,dp(10));body.addView(field,fp);
        strip=row(false);
        String[] labels={"Folders","All apps","Recently added"};
        for(int i=0;i<3;i++){
            int n=i;
            TextView t=tabs[i]=text(labels[i],14,ink,true);t.setGravity(Gravity.CENTER);
            t.setAutoSizeTextTypeUniformWithConfiguration(11,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            t.setOnClickListener(v->{tab=n;home();});
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),i==2?1.48f:1f);
            if(i!=2)p.rightMargin=dp(6);
            strip.addView(t,p);
        }
        body.addView(strip,lp(FILL,dp(48)));
        hint=text("",13,soft,false);hint.setGravity(Gravity.CENTER_VERTICAL); hint.setPadding(dp(2),0,0,0);
        body.addView(hint,lp(FILL,dp(40)));
        grid=new GridView(this);grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalScrollBarEnabled(false);grid.setHorizontalSpacing(dp(10));grid.setVerticalSpacing(dp(10));
        grid.setSelector(new ColorDrawable(0x447cbf9a));grid.setDrawSelectorOnTop(true);
        grid.setPadding(0,0,0,dp(16));grid.setClipToPadding(false);grid.setAdapter(adapter);
        grid.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->resize());
        grid.setOnItemClickListener((p,v,i,id)->{if(cards())open(names.get(i));else launch(shown.get(i));});
        grid.setOnItemLongClickListener((p,v,i,id)->{
            if(cards())pin(names.get(i));else move(shown.get(i));return true;
        });
        body.addView(grid,new LinearLayout.LayoutParams(FILL,0,1));
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){query=s.toString();refresh(true);}
        });
        search.setOnEditorActionListener((v,a,e)->{
            if(e!=null && e.getAction()!=KeyEvent.ACTION_DOWN)return true;
            if(!cards()&&!shown.isEmpty())launch(shown.get(0));
            else grid.requestFocus();
            return true;
        });
        setContentView(root);body.requestFocus();refresh(false);
        if(Build.VERSION.SDK_INT>=33)installBackHandler();
    }
    @android.annotation.TargetApi(33)
    private void installBackHandler(){
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::back);
    }
    private String readFolder(Intent intent){
        if(!PIN.equals(intent.getAction()))return null;
        String f=intent.getStringExtra("folder");
        return f!=null && (Arrays.asList(Sorter.NAMES).contains(f)||custom().contains(f))?f:null;
    }
    @Override protected void onNewIntent(Intent i){
        super.onNewIntent(i);setIntent(i);tab=0;open(readFolder(i));
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putString("folder",folder);b.putInt("tab",tab);b.putString("query",query);
        b.putInt("first",grid.getFirstVisiblePosition());b.putInt("offset",offset());
    }
    @Override protected void onStart(){
        super.onStart();
        IntentFilter f=new IntentFilter();f.addDataScheme("package");
        f.addAction(Intent.ACTION_PACKAGE_ADDED);f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(changes,f,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(changes,f);
        registered=true;
    }
    @Override protected void onResume(){super.onResume();scan();}
    @Override protected void onStop(){
        if(registered)unregisterReceiver(changes);registered=false;
        ui.removeCallbacks(rescan);serial++;super.onStop();
    }
    @Override protected void onDestroy(){
        scanner.shutdownNow();icons.shutdownNow();ui.removeCallbacksAndMessages(null);super.onDestroy();
    }
    private void scan(){
        int ticket=++serial;
        scanner.execute(()->{
            PackageManager pm=getPackageManager();
            List<Entry> batch=new ArrayList<>();
            Set<ComponentName> seen=new HashSet<>();
            try{
                Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                for(ResolveInfo ri:pm.queryIntentActivities(i,0)){
                    if(Thread.currentThread().isInterrupted())return;
                    ActivityInfo a=ri.activityInfo;
                    if(a==null || !a.exported || getPackageName().equals(a.packageName))continue;
                    try{
                        Entry entry=new Entry(pm,ri);
                        if(seen.add(entry.component))batch.add(entry);
                    }catch(RuntimeException ignored){ /* An app may disappear mid-scan. */ }
                }
                Collator c=Collator.getInstance();
                batch.sort((a,b)->c.compare(a.label,b.label));
            }catch(RuntimeException e){
                ui.post(()->{if(ticket==serial)hint.setText(R.string.scan_error);});return;
            }
            ui.post(()->{
                if(ticket!=serial||isDestroyed())return;
                boolean first=!ready;
                ready=true;all.clear();all.addAll(batch);regroup();
                if(first && savedIndex>0)grid.setSelectionFromTop(savedIndex,savedOffset);
            });
        });
    }
    private Set<String> custom(){return new TreeSet<>(prefs.getStringSet("custom",Collections.emptySet()));}
    private void regroup(){
        groups.clear();
        for(Entry a:all){
            a.group=Sorter.folder(prefs.getString("move."+a.pkg,null),a.automatic);
            a.groupSearch=Sorter.norm(a.group);
            groups.computeIfAbsent(a.group,x->new ArrayList<>()).add(a);
        }
        names.clear();names.addAll(groups.keySet());
        if(names.remove("Other"))names.add("Other");
        refresh(false);
    }
    private boolean cards(){return folder==null && tab==0 && query.trim().isEmpty();}
    private int offset(){return grid.getChildCount()==0?0:grid.getChildAt(0).getTop();}
    private void resize(){
        int n=Math.max(1,Math.min(cards()?5:10,(grid.getWidth()+dp(10))/dp(cards()?158:84)));
        if(grid.getWidth()<=0)return;
        if(columns!=n){columns=n;grid.setNumColumns(n);}
    }
    private void refresh(boolean reset){
        int pos=reset?0:grid.getFirstVisiblePosition(), top=reset?0:offset();
        boolean finding=!query.trim().isEmpty();
        boolean inside=folder!=null;
        close.setVisibility(query.isEmpty()?View.INVISIBLE:View.VISIBLE);
        strip.setVisibility(inside||finding?View.GONE:View.VISIBLE);
        title.setText(inside?"‹  "+folder:"Tuck");
        title.setContentDescription(inside?"Back to folders from "+folder:"Tuck");
        title.setClickable(inside);title.setFocusable(inside);
        menu.setText(inside?"Pin":"•••");menu.setContentDescription(inside?"Pin folder to Home":"Options");
        search.setHint(inside?"Search in "+folder:"Search apps or folders");
        for(int i=0;i<3;i++){
            boolean active=i==tab;
            button(tabs[i],active?accent:panel,24);
            tabs[i].setTextColor(active?onAccent:ink);tabs[i].setSelected(active);
        }
        String term=Sorter.norm(query);
        shown.clear();
        for(Entry a:all){
            if(inside && !a.group.equals(folder))continue;
            if(!finding || a.terms.contains(term) || (!inside&&a.groupSearch.contains(term)))shown.add(a);
        }
        if(!inside&&tab==2&&!finding)shown.sort((a,b)->Long.compare(b.installed,a.installed));
        if(finding)shown.sort(Comparator.comparingInt(a->a.labelSearch.startsWith(term)?0:1));
        int count=shown.size();
        info.setText(ready?count+(count==1?" app":" apps"):"");
        hint.setText(!ready?"Sorting your apps…":count==0?(finding?"No matches. Try another name.":inside?"This folder is empty.":"No launchable apps found."):
            cards()?"Tap a folder to open it. Hold to pin it.":!inside&&tab==2&&!finding?"Newest first · Hold an app to move it.":"Tap to launch. Hold an app to move it.");
        resize();adapter.notifyDataSetChanged();
        grid.setSelectionFromTop(Math.max(0,Math.min(pos,adapter.getCount()-1)),top);
    }
    private final int[][] palette={
        {0xffdcefe5,0xff152b23},{0xffe6e5fa,0xff24223a},{0xfff8e6d9,0xff32251e},
        {0xffdeeafa,0xff182738},{0xfff6e2eb,0xff35212c},{0xffefedd6,0xff2b2b1d}};
    private int shade(String name,boolean night){
        int n=Arrays.asList(Sorter.NAMES).indexOf(name);
        if(n<0)n=(name.hashCode()&0x7fffffff);
        return palette[n%palette.length][night?1:0];
    }
    private void icon(ImageView image,Entry a){
        Bitmap existing=cache.get(a.key);
        if(existing!=null){image.setImageBitmap(existing);return;}
        image.setImageDrawable(getPackageManager().getDefaultActivityIcon());
        if(icons.isShutdown())return;
        int px=Math.min(192,dp(54));
        icons.execute(()->{
            if(Thread.currentThread().isInterrupted())return;
            try{
                Bitmap bmp=cache.get(a.key);
                if(bmp==null){
                    Drawable d=a.resolve.loadIcon(getPackageManager()).mutate();
                    bmp=Bitmap.createBitmap(px,px,Bitmap.Config.ARGB_8888);
                    d.setBounds(0,0,px,px);d.draw(new Canvas(bmp));cache.put(a.key,bmp);
                }
                Bitmap result=bmp;
                ui.post(()->{if(!isDestroyed())image.setImageBitmap(result);});
            }catch(RuntimeException ignored){}
        });
    }
    private final class Adapter extends BaseAdapter {
        public int getCount(){return cards()?names.size():shown.size();}
        public Object getItem(int i){return cards()?names.get(i):shown.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int i,View unused,ViewGroup parent){
            LinearLayout box=row(true);
            if(cards()){
                String name=names.get(i);List<Entry> list=groups.get(name);
                box.setPadding(dp(9),dp(10),dp(9),dp(10));
                box.setBackground(round(shade(name,dark),23));
                LinearLayout caption=row(false);
                TextView heading=text(name,16,ink,true);
                heading.setAutoSizeTextTypeUniformWithConfiguration(12,16,1,android.util.TypedValue.COMPLEX_UNIT_SP);
                caption.setPadding(dp(5),0,dp(5),0);
                caption.addView(heading,new LinearLayout.LayoutParams(0,FILL,1));
                TextView count=text(" "+list.size(),13,soft,true);caption.addView(count);
                box.addView(caption,lp(FILL,dp(30)));
                box.setContentDescription(name+", "+list.size()+" apps. Hold to pin.");
                for(int y=0;y<2;y++){
                    LinearLayout line=row(false);
                    for(int x=0;x<3;x++){
                        int k=3*y+x;
                        ImageView im=new ImageView(LibraryActivity.this);
                        im.setPadding(dp(3),dp(4),dp(3),dp(4));
                        if(k<list.size())icon(im,list.get(k));
                        line.addView(im,new LinearLayout.LayoutParams(0,dp(50),1));
                    }
                    box.addView(line,lp(FILL,dp(50)));
                }
            }else{
                Entry a=shown.get(i);
                box.setGravity(Gravity.CENTER_HORIZONTAL);box.setPadding(0,dp(6),0,dp(6));
                ImageView im=new ImageView(LibraryActivity.this);icon(im,a);box.addView(im,lp(dp(50),dp(50)));
                TextView label=text(a.label,13,ink,true);label.setGravity(Gravity.CENTER);
                box.addView(label,lp(FILL,dp(26)));
                if(folder==null){
                    TextView sub=text(a.group,12,soft,false);sub.setGravity(Gravity.CENTER);
                    box.addView(sub,lp(FILL,dp(18)));
                }
                box.setContentDescription(a.label+", "+a.group+". Hold to move.");
            }
            return box;
        }
    }
    private void hideKeyboard(){
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(),0);
        search.clearFocus();
    }
    private void home(){open(null);}
    private void open(String name){
        hideKeyboard();folder=name;
        if(!query.isEmpty())search.setText("");
        refresh(true);
    }
    private void launch(Entry a){
        hideKeyboard();
        try{startActivity(Intent.makeMainActivity(a.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));}
        catch(ActivityNotFoundException|SecurityException ex){message("This app is unavailable.");scan();}
    }
    private void move(Entry a){
        List<String> choices=new ArrayList<>();
        choices.add("Automatic  ·  "+a.automatic);choices.add("+ New folder");
        choices.addAll(custom());choices.addAll(Arrays.asList(Sorter.NAMES));
        String current=prefs.getString("move."+a.pkg,null);
        new AlertDialog.Builder(this).setTitle("Move "+a.label)
            .setSingleChoiceItems(choices.toArray(new String[0]),current==null?0:choices.indexOf(current),(d,n)->{
                d.dismiss();
                if(n==1)newFolder(a);else assign(a,n==0?null:choices.get(n));
            }).setNegativeButton("Cancel",null).show();
    }
    private void newFolder(Entry a){
        EditText name=new EditText(this);name.setSingleLine();name.setHint("Folder name");
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        FrameLayout inset=new FrameLayout(this);inset.setPadding(dp(22),dp(10),dp(22),0);inset.addView(name);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("New folder").setView(inset)
                .setPositiveButton("Move",null).setNegativeButton("Cancel",null).show();
        d.getButton(-1).setOnClickListener(v->{
            String f=name.getText().toString().trim();
            if(f.isEmpty()){name.setError("Enter a name");return;}
            Set<String> available=custom();
            available.addAll(Arrays.asList(Sorter.NAMES));
            for(String old:available)if(old.equalsIgnoreCase(f)){f=old;break;}
            d.dismiss();assign(a,f);
        });
    }
    private void assign(Entry a,String target){
        SharedPreferences.Editor edit=prefs.edit();
        Set<String> folders=custom();
        if(target==null)edit.remove("move."+a.pkg);
        else{
            if(!Arrays.asList(Sorter.NAMES).contains(target))folders.add(target);
            edit.putString("move."+a.pkg,target);
        }
        edit.putStringSet("custom",folders).apply();regroup();
        message(a.label+" → "+a.group);
        if(folder!=null&&!groups.containsKey(folder))home();
    }
    private Bitmap shortcutIcon(String f){
        Bitmap b=Bitmap.createBitmap(216,216,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);c.drawColor(shade(f,false));
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(0xff124337);
        c.drawRoundRect(47,64,100,103,10,10,p);
        c.drawRoundRect(47,78,169,156,12,12,p);
        p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(48);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        c.drawText(f.substring(0,f.offsetByCodePoints(0,1)).toUpperCase(Locale.ROOT),108,134,p);
        return b;
    }
    private void pin(String f){
        try{
            ShortcutManager manager=getSystemService(ShortcutManager.class);
            if(manager!=null && manager.isRequestPinShortcutSupported()){
                Intent intent=new Intent(this,LibraryActivity.class).setAction(PIN).putExtra("folder",f)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
                ShortcutInfo shortcut=new ShortcutInfo.Builder(this,"folder-"+f)
                    .setShortLabel(f).setIcon(Icon.createWithAdaptiveBitmap(shortcutIcon(f)))
                    .setIntent(intent).build();
                if(manager.requestPinShortcut(shortcut,null))return;
            }
        }catch(RuntimeException ignored){}
        message("Your current launcher can’t pin this shortcut. Open the folder in Tuck.");
    }
    private void options(){
        String[] items={"Appearance","Refresh apps","How Tuck works"};
        new AlertDialog.Builder(this).setTitle("Tuck").setItems(items,(d,i)->{
            if(i==0)new AlertDialog.Builder(this).setTitle("Appearance")
                .setSingleChoiceItems(new String[]{"Follow system","Light","AMOLED black"},prefs.getInt("theme",0),(a,n)->{
                    prefs.edit().putInt("theme",n).apply();a.dismiss();recreate();
                }).show();
            if(i==1){cache.evictAll();scan();message("Refreshing apps…");}
            if(i==2)new AlertDialog.Builder(this).setTitle("Your app library")
                .setMessage("Tuck sorts apps on this profile using Android categories and local rules. New installs appear when you open Tuck or a pinned folder. Unknown apps go to Other.\n\nHold an app to move it or create a folder. Choose Automatic to undo a move. Empty folders disappear.\n\nHold a folder to pin a shortcut. Your existing Home layout stays in place.\n\nCtrl+F to search · Enter to open · Esc to go back · Ctrl+M to move a selected app.\n\nTuck 1.0 · Offline · No tracking")
                .setPositiveButton("Done",null).show();
        }).show();
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(e.getAction()==KeyEvent.ACTION_DOWN && e.getRepeatCount()==0){
            int k=e.getKeyCode();
            if(k==KeyEvent.KEYCODE_ESCAPE){back();return true;}
            if(e.isCtrlPressed() && k==KeyEvent.KEYCODE_F){search.requestFocus();search.selectAll();return true;}
            if(e.isCtrlPressed() && k==KeyEvent.KEYCODE_M && grid.hasFocus()){
                int i=grid.getSelectedItemPosition();
                if(i>=0 && i<adapter.getCount()){if(cards())pin(names.get(i));else move(shown.get(i));}
                return true;
            }
            if(search.hasFocus() && k==KeyEvent.KEYCODE_DPAD_DOWN && adapter.getCount()>0){
                grid.requestFocus();grid.setSelection(0);return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }
    @Override public void onBackPressed(){back();}
    private void back(){
        if(!query.isEmpty()){search.setText("");hideKeyboard();}
        else if(folder!=null || tab!=0){tab=0;home();}
        else finish();
    }
}
