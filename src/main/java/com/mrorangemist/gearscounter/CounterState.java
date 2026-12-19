package com.mrorangemist.gearscounter;

public final class CounterState {
    private int windCharges;
    private int enderPearls;

    public CounterState(int windCharges, int enderPearls) {
        reset(windCharges, enderPearls);
    }

    public void reset(int windCharges, int enderPearls) {
        this.windCharges = Math.max(0, windCharges);
        this.enderPearls = Math.max(0, enderPearls);
    }

    public void setCounts(int windCharges, int enderPearls) {
        this.windCharges = Math.max(0, windCharges);
        this.enderPearls = Math.max(0, enderPearls);
    }

    public void useWindCharge() {
        if (windCharges > 0) {
            windCharges--;
        }
    }

    public void useEnderPearl() {
        if (enderPearls > 0) {
            enderPearls--;
        }
    }

    public void useBoth() {
        useWindCharge();
        useEnderPearl();
    }

    public int getWindCharges() {
        return windCharges;
    }

    public int getEnderPearls() {
        return enderPearls;
    }
}
