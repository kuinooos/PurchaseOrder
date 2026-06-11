// ==========================================
// 1. 采购单核心领域对象 (Context)
// ==========================================
import java.util.ArrayList;
import java.util.List;

public class PurchaseOrder {
    private final String orderId;
    private String supplier;
    private List<String> items;
    private double totalAmount;
    private PurchaseOrderState state;

    public PurchaseOrder(String orderId) {
        this.orderId = orderId;
        this.items = new ArrayList<>();
        // 初始状态默认为草稿状态
        this.state = new DraftState();
    }

    // 委托状态类执行具体业务操作
    public void edit(List<String> items, String supplier, double totalAmount) {
        this.state.edit(this, items, supplier, totalAmount);
    }

    public void approve() {
        this.state.approve(this);
    }

    public void cancel() {
        this.state.cancel(this);
    }

    public void createWarehouseEntry() {
        this.state.createWarehouseEntry(this);
    }

    public void createInvoice() {
        this.state.createInvoice(this);
    }

    public void pay() {
        this.state.pay(this);
    }

    public void returnGoods() {
        this.state.returnGoods(this);
    }

    // 状态切换内部接口
    public void setState(PurchaseOrderState state) {
        System.out.printf("【状态流转】采购单 [%s]: %s -> %s\n", 
                this.orderId, this.state.getStateName(), state.getStateName());
        this.state = state;
    }

    // Getter / Setter
    public PurchaseOrderState getState() { return state; }
    public String getOrderId() { return orderId; }
    public String getSupplier() { return supplier; }
    public void setSupplier(String supplier) { this.supplier = supplier; }
    public List<String> getItems() { return items; }
    public void setItems(List<String> items) { this.items = items; }
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
}

// ==========================================
// 2. 状态模式接口与抽象基类 (State)
// ==========================================
interface PurchaseOrderState {
    void edit(PurchaseOrder order, List<String> items, String supplier, double totalAmount);
    void approve(PurchaseOrder order);
    void cancel(PurchaseOrder order);
    void createWarehouseEntry(PurchaseOrder order);
    void createInvoice(PurchaseOrder order);
    void pay(PurchaseOrder order);
    void returnGoods(PurchaseOrder order);
    String getStateName();
}

// 抽象状态基类：默认实现操作拦截并抛出异常，减少子类模板代码
abstract class AbstractOrderState implements PurchaseOrderState {
    @Override
    public void edit(PurchaseOrder order, List<String> items, String supplier, double totalAmount) {
        throw new IllegalStateException(String.format("错误：当前状态 [%s] 禁止执行 [编辑采购单] 操作！", getStateName()));
    }

    @Override
    public void approve(PurchaseOrder order) {
        throw new IllegalStateException(String.format("错误：当前状态 [%s] 禁止执行 [审批采购单] 操作！", getStateName()));
    }

    @Override
    public void cancel(PurchaseOrder order) {
        throw new IllegalStateException(String.format("错误：当前状态 [%s] 禁止执行 [取消采购单] 操作！", getStateName()));
    }

    @Override
    public void createWarehouseEntry(PurchaseOrder order) {
        throw new IllegalStateException(String.format("错误：当前状态 [%s] 禁止执行 [生成入库单] 操作！", getStateName()));
    }

    @Override
    public void createInvoice(PurchaseOrder order) {
        throw new IllegalStateException(String.format("错误：当前状态 [%s] 禁止执行 [生成发票] 操作！", getStateName()));
    }

    @Override
    public void pay(PurchaseOrder order) {
        throw new IllegalStateException(String.format("错误：当前状态 [%s] 禁止执行 [付款] 操作！", getStateName()));
    }

    @Override
    public void returnGoods(PurchaseOrder order) {
        throw new IllegalStateException(String.format("错误：当前状态 [%s] 禁止执行 [退货退款] 操作！", getStateName()));
    }
}

// ==========================================
// 3. 具体状态类实现
// ==========================================

// A. 草稿状态
class DraftState extends AbstractOrderState {
    @Override
    public void edit(PurchaseOrder order, List<String> items, String supplier, double totalAmount) {
        order.setItems(items);
        order.setSupplier(supplier);
        order.setTotalAmount(totalAmount);
        System.out.printf("【编辑操作】采购单 [%s] 成功修改商品及供应商信息。\n", order.getOrderId());
    }

    @Override
    public void approve(PurchaseOrder order) {
        // 使用加分项：责任链验证必填数据
        ValidationHandler chain = ValidationChainFactory.getApprovalChain();
        chain.validate(order); // 若校验不通过，将向外抛出异常

        System.out.printf("【业务操作】采购单 [%s] 审批通过。\n", order.getOrderId());
        order.setState(new ApprovedState());
    }

    @Override
    public void cancel(PurchaseOrder order) {
        System.out.printf("【业务操作】采购单 [%s] 被用户手动取消。\n", order.getOrderId());
        order.setState(new CancelledState());
    }

    @Override
    public String getStateName() { return "草稿"; }
}

// B. 已审批状态
class ApprovedState extends AbstractOrderState {
    @Override
    public void createWarehouseEntry(PurchaseOrder order) {
        System.out.printf("【业务操作】采购单 [%s] 执行入库操作，生成关联入库单。\n", order.getOrderId());
        order.setState(new InStockState());
    }

    @Override
    public void cancel(PurchaseOrder order) {
        System.out.printf("【业务操作】采购单 [%s] 已完成审批但未入库，执行取消。\n", order.getOrderId());
        order.setState(new CancelledState());
    }

    @Override
    public String getStateName() { return "已审批"; }
}

// C. 已入库状态
class InStockState extends AbstractOrderState {
    @Override
    public void createInvoice(PurchaseOrder order) {
        System.out.printf("【业务操作】采购单 [%s] 开票完成，生成关联财务发票。\n", order.getOrderId());
        order.setState(new InvoicedState());
    }

    @Override
    public void returnGoods(PurchaseOrder order) {
        System.out.printf("【业务操作】采购单 [%s] 发起退货，生成退货出库单并返还款项。\n", order.getOrderId());
        order.setState(new ReturnedState());
    }

    @Override
    public String getStateName() { return "已入库"; }
}

// D. 已开票状态
class InvoicedState extends AbstractOrderState {
    @Override
    public void pay(PurchaseOrder order) {
        System.out.printf("【业务操作】采购单 [%s] 基于增值税发票完成线上付款核销。\n", order.getOrderId());
        order.setState(new PaidState());
    }

    @Override
    public String getStateName() { return "已开票"; }
}

// E. 已付款状态 (终态)
class PaidState extends AbstractOrderState {
    @Override
    public String getStateName() { return "已付款"; }
}

// F. 已取消状态 (终态)
class CancelledState extends AbstractOrderState {
    @Override
    public String getStateName() { return "已取消"; }
}

// G. 退货完结状态 (终态)
class ReturnedState extends AbstractOrderState {
    @Override
    public String getStateName() { return "已退货完结"; }
}

// ==========================================
// 4. 加分项：审批校验责任链 (Chain of Responsibility)
// ==========================================
abstract class ValidationHandler {
    protected ValidationHandler next;

    public void setNext(ValidationHandler next) {
        this.next = next;
    }

    public abstract void validate(PurchaseOrder order);
}

// 供应商信息必填校验器
class SupplierValidator extends ValidationHandler {
    @Override
    public void validate(PurchaseOrder order) {
        if (order.getSupplier() == null || order.getSupplier().trim().isEmpty()) {
            throw new IllegalArgumentException("【校验拦截】审批失败：采购单的 [供应商] 不能为空！");
        }
        if (next != null) next.validate(order);
    }
}

// 采购商品明细必填校验器
class ItemsValidator extends ValidationHandler {
    @Override
    public void validate(PurchaseOrder order) {
        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw new IllegalArgumentException("【校验拦截】审批失败：采购单内未添加任何商品！");
        }
        if (next != null) next.validate(order);
    }
}

// 责任链工厂类
class ValidationChainFactory {
    public static ValidationHandler getApprovalChain() {
        ValidationHandler supplierVal = new SupplierValidator();
        ValidationHandler itemsVal = new ItemsValidator();
        supplierVal.setNext(itemsVal);
        return supplierVal;
    }
}