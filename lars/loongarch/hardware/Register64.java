package lars.loongarch.hardware;

import java.util.*;

import lars.GuiHighlightMirror;

public class Register64 extends Observable {
    private String name;
    private int number;
    private long resetValue;
    private volatile long value; // 使用long存储64位值

    /**
     * 构造函数
     * @param n 寄存器名称（如"$r0", "$r1"）
     * @param num 寄存器编号（0-31）
     * @param val 初始值（64位）
     */
    public Register64(String n, int num, long val) {
        name = n;
        number = num;
        value = val;
        resetValue = val;
    }

    /**
     * 获取寄存器名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取寄存器值（会通知观察者）
     */
    public synchronized long getValue() {
        notifyAnyObservers(AccessNotice.READ);
        return value;
    }

    /**
     * 获取寄存器值（不通知观察者）
     */
    public synchronized long getValueNoNotify() {
        return value;
    }

    /**
     * 设置寄存器值
     * @param val 新值
     * @return 旧值
     */
    public synchronized long setValue(long val) {
        long old = value;
        value = val;
        notifyAnyObservers(AccessNotice.WRITE);
        GuiHighlightMirror.onRegister64Write(this);
        return old;
    }

    /**
     * 设置寄存器值（不通知观察者，用于测试）
     * @param val 新值
     * @return 旧值
     */
    public synchronized long setValueNoNotify(long val) {
        long old = value;
        value = val;
        return old;
    }

    /**
     * 重置为初始值
     */
    public synchronized void resetValue() {
        value = resetValue;
    }

    /**
     * 获取重置值
     */
    public long getResetValue() {
        return resetValue;
    }

    /**
     * 修改重置值
     */
    public synchronized void changeResetValue(long reset) {
        resetValue = reset;
    }

    /**
     * 获取寄存器编号
     */
    public int getNumber() {
        return number;
    }

    /**
     * 通知观察者
     */
    private void notifyAnyObservers(int type) {
        if (this.countObservers() > 0) {
            this.setChanged();
            this.notifyObservers(new RegisterAccessNotice(type, this.name));
        }
    }
}
