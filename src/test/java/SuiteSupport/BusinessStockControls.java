package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod;
import java.awt.Component;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;

final class BusinessStockControls {
    final JComboBox<String> sales = new JComboBox<>(new String[] {"مباشر", "غير مباشر"});
    final JComboBox<String> purchases = new JComboBox<>(new String[] {"مباشر", "غير مباشر"});

    private final JComboBox<String> cost =
            new JComboBox<>(new String[] {"متوسط التكلفة", "آخر سعر شراء"});

    javax.swing.JPanel panel() {
        var panel = new javax.swing.JPanel(new java.awt.GridLayout(0, 2, 8, 6));
        panel.add(new javax.swing.JLabel("المبيعات — ثابت طوال الرن"));
        panel.add(sales);
        panel.add(new javax.swing.JLabel("المشتريات — ثابت طوال الرن"));
        panel.add(purchases);
        panel.add(new javax.swing.JLabel("طريقة التكلفة — ثابتة طوال الرن"));
        panel.add(cost);
        return panel;
    }

    String costPolicy() {
        return cost.getSelectedIndex() == 0 ? "PricesAverage" : "LastPrice";
    }

    static JComboBox<StocktakingMethod> inventory() {
        var control = new JComboBox<>(StocktakingMethod.values());
        control.setRenderer(inventoryRenderer());
        return control;
    }

    static DefaultListCellRenderer inventoryRenderer() {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean selected, boolean focused) {
                return super.getListCellRendererComponent(
                        list,
                        value == StocktakingMethod.PERIODIC ? "جرد دوري" : "جرد مستمر",
                        index,
                        selected,
                        focused);
            }
        };
    }
}
