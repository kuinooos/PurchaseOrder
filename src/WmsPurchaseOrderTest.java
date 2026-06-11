import java.util.Arrays;
import java.util.Collections;

public class WmsPurchaseOrderTest {
    public static void main(String[] args) {
        testNormalFlowToPaid();
        testNormalFlowToReturned();
        testNormalFlowToCancelled();
        testAbnormalValidationDraft();
        testAbnormalInvoiceBeforeInStock();
        testAbnormalCancelAfterInStock();
    }

    // 1. 正常流1：草稿 -> 编辑 -> 审批 -> 入库 -> 开票 -> 付款 (闭环)
    private static void testNormalFlowToPaid() {
        System.out.println("\n--- [测试案例 1] 正常流：完整采购结算闭环 ---");
        PurchaseOrder order = new PurchaseOrder("PO-001");
        try {
            order.edit(Arrays.asList("HP打印机", "墨盒"), "北京得力供应商", 4500.0);
            order.approve();
            order.createWarehouseEntry();
            order.createInvoice();
            order.pay();
            System.out.println("测试 1 运行成功，采购单状态为: " + order.getState().getStateName());
        } catch (Exception e) {
            System.err.println("测试 1 发生异常: " + e.getMessage());
        }
    }

    // 2. 正常流2：草稿 -> 编辑 -> 审批 -> 入库 -> 发起退货完结 (退货流)
    private static void testNormalFlowToReturned() {
        System.out.println("\n--- [测试案例 2] 正常流：入库后发起退货完结 ---");
        PurchaseOrder order = new PurchaseOrder("PO-002");
        try {
            order.edit(Arrays.asList("扫描仪"), "广州佳能供应商", 8000.0);
            order.approve();
            order.createWarehouseEntry();
            order.returnGoods();
            System.out.println("测试 2 运行成功，采购单状态为: " + order.getState().getStateName());
        } catch (Exception e) {
            System.err.println("测试 2 发生异常: " + e.getMessage());
        }
    }

    // 3. 正常流3：审批后未入库取消
    private static void testNormalFlowToCancelled() {
        System.out.println("\n--- [测试案例 3] 正常流：审批通过未入库直接取消 ---");
        PurchaseOrder order = new PurchaseOrder("PO-003");
        try {
            order.edit(Arrays.asList("服务器"), "联想供应商", 50000.0);
            order.approve();
            order.cancel();
            System.out.println("测试 3 运行成功，采购单状态为: " + order.getState().getStateName());
        } catch (Exception e) {
            System.err.println("测试 3 发生异常: " + e.getMessage());
        }
    }

    // 4. 异常流1：草稿单据无数据进行审批（责任链校验拦截）
    private static void testAbnormalValidationDraft() {
        System.out.println("\n--- [测试案例 4] 异常流：草稿数据不全直接审批 ---");
        PurchaseOrder order = new PurchaseOrder("PO-004");
        try {
            // 未添加商品和供应商信息，直接发起审批
            order.approve();
        } catch (Exception e) {
            System.out.println("成功捕获异常提示: " + e.getMessage());
        }
    }

    // 5. 异常流2：未审批直接开票 / 未入库前强行开票（前置依赖拦截）
    private static void testAbnormalInvoiceBeforeInStock() {
        System.out.println("\n--- [测试案例 5] 异常流：未入库强行发起开票 ---");
        PurchaseOrder order = new PurchaseOrder("PO-005");
        try {
            order.edit(Arrays.asList("工控电脑"), "东华软通", 12000.0);
            order.approve();
            // 直接尝试开票 (入库前)
            order.createInvoice();
        } catch (Exception e) {
            System.out.println("成功捕获异常提示: " + e.getMessage());
        }
    }

    // 6. 异常流3：已入库单据禁止取消
    private static void testAbnormalCancelAfterInStock() {
        System.out.println("\n--- [测试案例 6] 异常流：已入库采购单禁止取消 ---");
        PurchaseOrder order = new PurchaseOrder("PO-006");
        try {
            order.edit(Arrays.asList("扫码枪"), "霍尼韦尔供应商", 6000.0);
            order.approve();
            order.createWarehouseEntry();
            // 尝试取消 (入库后)
            order.cancel();
        } catch (Exception e) {
            System.out.println("成功捕获异常提示: " + e.getMessage());
        }
    }
}