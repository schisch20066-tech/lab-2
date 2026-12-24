package com.example.expensetracker;
import android.app.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import android.widget.*;
import android.view.View;

public class Check extends Instrumentation {
    MainActivity a;
    EditText title,amount;
    Spinner type;
    LinearLayout list;
    boolean second;
    public void onCreate(Bundle b) {
        super.onCreate(b);
        second = "2".equals(b.getString("phase"));
        start();
    }
    void add(String name,String value,int kind){
        title.setText(name);
        amount.setText(value);
        type.setSelection(kind);
        a.findViewById(R.id.addButton).performClick();
    }
    String money(int id) {
        return ((TextView)a.findViewById(id)).getText().toString().replaceAll("[^0-9,-]","");
    }
    void check(String label,int n,String balance){
        String value=money(R.id.balanceText);
        String msg=label+" | "+list.getChildCount()+" | "+money(R.id.incomeText)+" | "+money(R.id.expenseText)+" | "+value;
        if(list.getChildCount()!=n || !value.equals(balance)) throw new AssertionError(msg);
        Log.i("Lab2","PASS "+msg);
    }
    void remove(int i){ ((LinearLayout)list.getChildAt(i)).getChildAt(1).performClick(); }
    void pause(int ms){waitForIdleSync();SystemClock.sleep(ms);}
    @Override public void onStart(){
        a=(MainActivity)startActivitySync(getTargetContext().getPackageManager().getLaunchIntentForPackage("com.example.expensetracker"));
        waitForIdleSync();
        runOnMainSync(()->{
            title=a.findViewById(R.id.titleInput);
            amount=a.findViewById(R.id.amountInput);
            type=a.findViewById(R.id.typeSpinner);
            list=a.findViewById(R.id.transactionsContainer);
            check(second?"restart":"initial",second?4:0,second?"23449,50":"0,00");
        });
        pause(4000);
        if(!second){
            runOnMainSync(()->{
                add("Зарплата","25000",1);check("salary",1,"25000,00");
                add("Продукты","1250,50",0);check("food",2,"23749,50");
                add("Интернет","600.00",0);check("internet",3,"23149,50");
                add("Возврат денег","300",1);check("refund",4,"23449,50");
                if(!money(R.id.incomeText).equals("25300,00")||!money(R.id.expenseText).equals("1850,50"))throw new AssertionError();
            });
            pause(6000);
        }
        runOnMainSync(()->((ScrollView)a.findViewById(R.id.balanceText).getParent().getParent()).fullScroll(View.FOCUS_DOWN));
        pause(5500);
        if(second){
            runOnMainSync(()->remove(2));pause(5500);
            runOnMainSync(()->a.confirmation.getButton(-2).performClick());pause(700);
            runOnMainSync(()->{check("cancel",4,"23449,50");remove(2);});pause(900);
            runOnMainSync(()->a.confirmation.getButton(-1).performClick());pause(1000);
            runOnMainSync(()->{check("delete internet",3,"24049,50");remove(0);});pause(900);
            runOnMainSync(()->a.confirmation.getButton(-1).performClick());pause(1000);
            runOnMainSync(()->{
                check("negative",2,"-950,50");
                add("   ","12",0);
                if(title.getError()==null)throw new AssertionError();
                check("blank title",2,"-950,50");
                for(String v:new String[]{"","0","-10","abc","10,123","1.000","92233720368547758.08"}){
                    add("Тест",v,0);
                    if(amount.getError()==null)throw new AssertionError(v);
                    check("reject ["+v+"]",2,"-950,50");
                }
            });
        }
        pause(1500);
        finish(Activity.RESULT_OK,new Bundle());
    }
}
