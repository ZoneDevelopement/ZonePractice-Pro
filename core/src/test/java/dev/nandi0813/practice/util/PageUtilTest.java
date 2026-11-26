package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

final class PageUtilTest {

    @BeforeAll
    static void startServer() {
        MockBukkit.mock();
    }

    @AfterAll
    static void stopServer() {
        MockBukkit.unmock();
    }

    private static List<ItemStack> items(int n) {
        List<ItemStack> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new ItemStack(Material.STONE));
        }
        return list;
    }

    @Test
    void pageItemsAreSliced() {
        List<ItemStack> list = items(21);
        assertEquals(9, PageUtil.getPageItems(list, 1, 9).size());
        assertEquals(3, PageUtil.getPageItems(list, 3, 9).size());
        assertEquals(0, PageUtil.getPageItems(list, 4, 9).size());
    }

    @Test
    void pageValidity() {
        List<ItemStack> list = items(21);
        assertFalse(PageUtil.isPageValid(list, 0, 9));
        assertTrue(PageUtil.isPageValid(list, 3, 9));
        assertFalse(PageUtil.isPageValid(list, 4, 9));
        assertTrue(PageUtil.isPageValid(10, 2, 9));
        assertFalse(PageUtil.isPageValid(9, 2, 9));
    }

    @Test
    void maxPage() {
        assertEquals(3, PageUtil.getMaxPage(items(21), 9));
        assertEquals(1, PageUtil.getMaxPage(items(0), 9));
        assertEquals(1, PageUtil.getMaxPage(items(9), 9));
    }
}
