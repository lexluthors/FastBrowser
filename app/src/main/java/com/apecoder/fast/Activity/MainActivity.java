package com.apecoder.fast.Activity;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.apecoder.fast.R;
import com.apecoder.fast.bean.EventTitle;
import com.apecoder.fast.bean.FragmentData;
import com.apecoder.fast.bean.OutLinkEvent;
import com.apecoder.fast.bean.TabEvent;
import com.apecoder.fast.fragment.WebFragment;
import com.apecoder.fast.util.OtherUtils;
import com.apecoder.fast.widget.DiyDialog;
import com.chad.library.adapter.base.BaseQuickAdapter;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;
import com.github.ikidou.fragmentBackHandler.BackHandlerHelper;
import com.tbruyelle.rxpermissions2.Permission;
import com.tbruyelle.rxpermissions2.RxPermissions;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.ArrayList;
import java.util.List;

import io.reactivex.functions.Consumer;

import static com.apecoder.fast.fragment.WebFragment.ARG_PARAM3;

public class MainActivity extends AppCompatActivity {
    FrameLayout container;
    ImageView houtui;
    ImageView qianjin;
    ImageView setting;
    ImageView home;
    LinearLayout add;
    LinearLayout layout;
    LinearLayout activityMain;
    TextView fragmentNum;

    //	@BindView(R.id.clear_edittext)
//	ClearEditText clearEdittext;
//	@BindView(R.id.toolbar)
//    Toolbar toolbar;
//	@BindView(R.id.activity_main)
//    LinearLayout activityMain;
    Bitmap bitmap;
    FragmentTransaction transaction;
    String currentFlag = "";
    boolean isFirstLaunch = true;  // 标记是否首次启动（区分首次 onCreate 和从后台恢复）

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // findViewById
        container = findViewById(R.id.container);
        houtui = findViewById(R.id.houtui);
        qianjin = findViewById(R.id.qianjin);
        setting = findViewById(R.id.setting);
        home = findViewById(R.id.home);
        add = findViewById(R.id.add);
        layout = findViewById(R.id.layout);
        activityMain = findViewById(R.id.activity_main);
        fragmentNum = findViewById(R.id.fragmentNum);

        // 设置点击事件
        houtui.setOnClickListener(v -> EventBus.getDefault().post(new TabEvent(1, currentFlag)));
        qianjin.setOnClickListener(v -> EventBus.getDefault().post(new TabEvent(2, currentFlag)));
        setting.setOnClickListener(v -> EventBus.getDefault().post(new TabEvent(3, currentFlag)));
        home.setOnClickListener(v -> EventBus.getDefault().post(new TabEvent(4, currentFlag)));
        add.setOnClickListener(v -> showDialog());

        EventBus.getDefault().register(this);

        // 先初始化 bitmap（getDataFromBrowser 内部会用到）
        bitmap = BitmapFactory.decodeResource(getResources(), R.mipmap.icon_fast);

        // 处理外部 URL 意图（可能已添加 tab）
        getDataFromBrowser(getIntent());

        // 仅在首次启动且没有 tab 时才创建默认 tab
        // savedInstanceState != null 表示 Activity 重建，FragmentManager 已恢复 Fragment
        if (savedInstanceState == null && fragmentDataList.isEmpty()) {
            transaction = getSupportFragmentManager().beginTransaction();
            WebFragment webFragment = WebFragment.newInstance("", "");
            currentFlag = webFragment.getArguments().getString(ARG_PARAM3);
            transaction.add(R.id.container, webFragment);
            transaction.commitAllowingStateLoss();

            FragmentData fragmentData = new FragmentData();
            fragmentData.setTitle("主页");
            fragmentData.setFragment(webFragment);
            fragmentData.setIcon(bitmap);
            fragmentDataList.add(fragmentData);
        } else if (savedInstanceState != null) {
            // Activity 重建：从已恢复的 Fragment 重建 fragmentDataList
            List<Fragment> fragments = getSupportFragmentManager().getFragments();
            for (Fragment fragment : fragments) {
                if (fragment instanceof WebFragment) {
                    FragmentData fragmentData = new FragmentData();
                    fragmentData.setTitle("主页");  // title 会由 EventBus 更新
                    fragmentData.setFragment(fragment);
                    fragmentData.setIcon(bitmap);
                    fragmentDataList.add(fragmentData);
                }
            }
            if (!fragmentDataList.isEmpty()) {
                Fragment lastFragment = fragmentDataList.get(fragmentDataList.size() - 1).getFragment();
                currentFlag = lastFragment.getArguments().getString(ARG_PARAM3);
            }
            fragmentNum.setText(String.valueOf(fragmentDataList.size()));
        }

        RxPermissions rxPermissions = new RxPermissions(this);
        rxPermissions.requestEach(Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.RECORD_AUDIO)
                .subscribe(new Consumer<Permission>() {
                    @Override
                    public void accept(Permission permission) throws Exception {
                        if (permission.granted) {
                            // 用户已经同意该权限
                        } else if (permission.shouldShowRequestPermissionRationale) {
                            // 用户拒绝了该权限，没有选中『不再询问』（Never ask again）,那么下次再次启动时，还会提示请求权限的对话框
                        } else {
                            // 用户拒绝了该权限，并且选中『不再询问』
                        }
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFirstLaunch) {
            // 从后台回来，创建新 Tab 并拉起输入法
            createNewTab();
        }
        isFirstLaunch = false;
    }

    /**
     * 创建新的 Tab 页（与点击加号功能一致）
     * 新 WebFragment 的 onResume() 会自动弹出输入法
     */
    private void createNewTab() {
        transaction = getSupportFragmentManager().beginTransaction();
        hideFragment();
        FragmentData fragmentData = new FragmentData();
        WebFragment webFragment = WebFragment.newInstance("", "");
        fragmentData.setTitle("主页");
        fragmentData.setFragment(webFragment);
        fragmentData.setIcon(bitmap);
        fragmentDataList.add(fragmentData);
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        transaction.add(R.id.container, webFragment);
        transaction.show(webFragment);
        transaction.commitAllowingStateLoss();
        fragmentNum.setText(String.valueOf(fragmentDataList.size()));
        currentFlag = webFragment.getArguments().getString(ARG_PARAM3);
    }

    @Override
    public void onBackPressed() {
        if (!BackHandlerHelper.handleBackPress(this)) {
            super.onBackPressed();
        }
    }

    RecyclerView recyclerView;
    List<FragmentData> fragmentDataList = new ArrayList<>();
    FragmentListAdapter adapter;
    DiyDialog dialog;

    private void addFragment(boolean isShowDialog) {
        adapter = new FragmentListAdapter(fragmentDataList);
        View view = getLayoutInflater().inflate(R.layout.dialog_list, null);
        recyclerView = view.findViewById(R.id.recyclerview);
        LinearLayout linearLayout = view.findViewById(R.id.add_fragment);
        recyclerView.setLayoutManager(new StaggeredGridLayoutManager(1, StaggeredGridLayoutManager.VERTICAL));
        recyclerView.setAdapter(adapter);
        dialog = OtherUtils.getMenuDialog(MainActivity.this, view);

        linearLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                transaction = getSupportFragmentManager().beginTransaction();
                hideFragment();
                dialog.dismiss();
                FragmentData fragmentData = new FragmentData();
                WebFragment webFragment = WebFragment.newInstance("", "");
                fragmentData.setTitle("主页");
                fragmentData.setFragment(webFragment);
                fragmentData.setIcon(bitmap);
                fragmentDataList.add(fragmentData);
                adapter.notifyDataSetChanged();
                transaction.add(R.id.container, webFragment);
                transaction.show(webFragment);
                transaction.commit();
                fragmentNum.setText(String.valueOf(fragmentDataList.size()));
                currentFlag = webFragment.getArguments().getString(ARG_PARAM3);

            }
        });
        if(isShowDialog){
            dialog.show();
        }

        adapter.setOnItemClickListener((adapter, view1, position) -> {
            dialog.dismiss();
            transaction = getSupportFragmentManager().beginTransaction();
            hideFragment();
            transaction.show(fragmentDataList.get(position).getFragment());
            transaction.commit();
            currentFlag = fragmentDataList.get(position).getFragment().getArguments().getString(ARG_PARAM3);
        });
    }

    private void hideFragment() {
        for (int i = 0; i < fragmentDataList.size(); i++) {
            transaction.hide(fragmentDataList.get(i).getFragment());
//            if(currentFlag.equals(fragmentDataList.get(i).getFragment().getArguments().getString(ARG_PARAM3))){
//            }
        }
    }

    private void removeFragment(Fragment fragment, String timestamp) {
        transaction = getSupportFragmentManager().beginTransaction();
        for (int i = 0; i < fragmentDataList.size(); i++) {
            String flag = fragmentDataList.get(i).getFragment().getArguments().getString(ARG_PARAM3);
            if (TextUtils.isEmpty(flag)) {
                continue;
            }
            if (flag.contentEquals(timestamp)) {
                transaction.remove(fragmentDataList.get(i).getFragment()).commit();
                fragmentDataList.remove(i);
                adapter.notifyDataSetChanged();
                if (fragmentDataList.size() > 0) {
                    //显示最后一个
                    transaction.show(fragmentDataList.get(fragmentDataList.size() - 1).getFragment());
                    currentFlag = fragmentDataList.get(fragmentDataList.size() - 1).getFragment().getArguments().getString(ARG_PARAM3);
                } else {
                    //新增一个fragment
                    dialog.dismiss();
                    dialog.cancel();
                    transaction = getSupportFragmentManager().beginTransaction();
                    FragmentData fragmentData = new FragmentData();
                    WebFragment webFragment = WebFragment.newInstance("", "");
                    fragmentData.setTitle("主页");
                    fragmentData.setFragment(webFragment);
                    fragmentData.setIcon(bitmap);
                    fragmentDataList.add(fragmentData);
                    transaction.add(R.id.container, webFragment);
                    transaction.show(webFragment);
                    transaction.commit();
                    currentFlag = webFragment.getArguments().getString(ARG_PARAM3);
                }
                adapter.notifyDataSetChanged();
                break;
            }
        }
        fragmentNum.setText(String.valueOf(fragmentDataList.size()));
    }
//
//    @Override
//    public boolean dispatchKeyEvent(@NonNull KeyEvent event) {
//        if (Build.VERSION.SDK_INT == 28) {
//            try {
//                ViewParent viewRootImpl = getWindow().getDecorView().getParent();
//                Class viewRootImplClass = viewRootImpl.getClass();
//
//                Field mAttachInfoField = viewRootImplClass.getDeclaredField("mAttachInfo");
//                mAttachInfoField.setAccessible(true);
//                Object mAttachInfo = mAttachInfoField.get(viewRootImpl);
//                Class mAttachInfoClass = mAttachInfo.getClass();
//
//                Field mHasWindowFocusField = mAttachInfoClass.getDeclaredField("mHasWindowFocus");
//                mHasWindowFocusField.setAccessible(true);
//                mHasWindowFocusField.set(mAttachInfo, true);
//                boolean mHasWindowFocus = (boolean) mHasWindowFocusField.get(mAttachInfo);
//
//            } catch (Exception e) {
//                e.printStackTrace();
//            }
//        }
//
//        return super.dispatchKeyEvent(event);
//    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        EventBus.getDefault().unregister(this);
    }

    //eventbus监听回调，主线程,更新列表title
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onMessageEvent(EventTitle eventTitle) {
        //更新列表title
        for (int i = 0; i < fragmentDataList.size(); i++) {
            String flag = fragmentDataList.get(i).getFragment().getArguments().getString(ARG_PARAM3);
            assert flag != null;
            if (flag.equals(eventTitle.getFlag())) {
                fragmentDataList.get(i).setTitle(eventTitle.getTitle());
                if (null != adapter) {
                    adapter.notifyDataSetChanged();
                }
            }
        }
    }


    private void showDialog() {
        if (dialog == null) {
            addFragment(true);
        } else {
            dialog.show();
        }
    }

    class FragmentListAdapter extends BaseQuickAdapter<FragmentData, BaseViewHolder> {
        Context mContext;
        String mAttchment;
        String mDatetime;

        public FragmentListAdapter(List<FragmentData> mData) {
            super(R.layout.item_list, mData);
        }

        public void setAttachment(String attchment, Context context, String dateTime) {
            mContext = context;
            mAttchment = attchment;
            mDatetime = dateTime;
        }

        @Override
        protected void convert(BaseViewHolder helper, FragmentData mListBean) {
            ImageView mLogoGoods = (ImageView) helper.getView(R.id.iv);
            helper.setText(R.id.tv, mListBean.getTitle());
            mLogoGoods.setImageBitmap(mListBean.getIcon());
            ImageView close = helper.getView(R.id.close_fragment);
            close.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (fragmentDataList.size() == 1) {
                        return;
                    }
                    removeFragment(mListBean.getFragment(), mListBean.getFragment().getArguments().getString(ARG_PARAM3));
//                    fragmentDataList.remove(helper.getAdapterPosition());
//                    notifyDataSetChanged();
                }
            });
        }

    }


    /**
     * 使用singleTask启动模式的Activity在系统中只会存在一个实例。
     * 如果这个实例已经存在，intent就会通过onNewIntent传递到这个Activity。
     * 否则新的Activity实例被创建。
     */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        getDataFromBrowser(intent);
    }

    /**
     * 作为三方浏览器打开传过来的值
     * Scheme: https
     * host: www.jianshu.com
     * path: /p/1cbaf784c29c
     * url = scheme + "://" + host + path;
     */
    private void getDataFromBrowser(Intent intent) {
        Uri data = intent.getData();
        if (data != null) {
            try {
                String scheme = data.getScheme();
                String host = data.getHost();
                String path = data.getPath();
                String text = "Scheme: " + scheme + "\n" + "host: " + host + "\n" + "path: " + path;
                Log.e("data啊噶是噶是大概", text);
                String url = scheme + "://" + host + path;
                EventBus.getDefault().post(new OutLinkEvent(url));

                addFragment(false);
                transaction = getSupportFragmentManager().beginTransaction();
                hideFragment();
                dialog.dismiss();
                FragmentData fragmentData = new FragmentData();
                WebFragment webFragment = WebFragment.newInstance(url, "");
                fragmentData.setTitle("主页");
                fragmentData.setFragment(webFragment);
                fragmentData.setIcon(bitmap);
                fragmentDataList.add(fragmentData);
                adapter.notifyDataSetChanged();
                transaction.add(R.id.container, webFragment);
                transaction.show(webFragment);
                transaction.commit();
                fragmentNum.setText(String.valueOf(fragmentDataList.size()));
                currentFlag = webFragment.getArguments().getString(ARG_PARAM3);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
