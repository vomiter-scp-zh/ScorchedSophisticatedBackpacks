package com.vomiter.scorchedbackpacks.upgrade;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import top.ribs.scguns.client.screen.MechanicalPressRecipe;
import top.ribs.scguns.item.IAmmo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class AmmoCrafting {
    private AmmoCrafting() {}

    public static boolean craft(InventoryHandler inventory, MechanicalPressRecipe recipe, Level level) {
        Optional<Plan> planned = plan(inventory, recipe, level);
        if (planned.isEmpty()) {
            return false;
        }
        Plan plan = planned.get();
        // Revalidate every slot before the first mutation. The transaction runs on the server thread.
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!ItemStack.matches(inventory.getStackInSlot(slot), plan.before().get(slot))) {
                return false;
            }
        }
        List<ItemStack> result = plan.after();
        if (plan.moldSlot() >= 0) {
            ItemStack mold = result.get(plan.moldSlot());
            if (mold.isDamageableItem() && mold.hurt(1, level.random, null)) {
                mold.shrink(1);
            }
        }
        // Write only changed physical slots; use the storage's own save/tracking hooks.
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!ItemStack.matches(plan.before().get(slot), result.get(slot))) {
                inventory.setStackInSlot(slot, result.get(slot));
            }
        }
        return true;
    }

    public static Optional<Plan> plan(InventoryHandler inventory, MechanicalPressRecipe recipe, Level level) {
        ItemStack output = recipe.getResultItem(level.registryAccess());
        List<Ingredient> ingredients = recipe.getIngredients();
        if (output.isEmpty() || !(output.getItem() instanceof IAmmo) || ingredients.isEmpty() || ingredients.size() > 3
                || ingredients.stream().anyMatch(Ingredient::isEmpty)) {
            return Optional.empty();
        }
        List<ItemStack> before = new ArrayList<>();
        int[] available = new int[inventory.getSlots()];
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot).copy();
            before.add(stack);
            // Do not turn virtual or blocked slots into physical crafting materials.
            if (inventory.isSlotAccessible(slot) && !inventory.isInfinite(slot)) {
                available[slot] = inventory.extractItem(slot, stack.getCount(), true).getCount();
            }
        }
        List<Ingredient> ordered = new ArrayList<>(ingredients);
        // Prefer narrow ingredients, then backtrack when tags overlap (e.g. an ingot tag plus a specific ingot).
        ordered.sort(Comparator.comparingInt(ingredient -> countCandidates(ingredient, before, available)));
        if (!recipe.requiresMold()) {
            return planWithMold(inventory, before, available, ordered, output, -1);
        }
        for (int slot = 0; slot < available.length; slot++) {
            if (available[slot] > 0 && recipe.getMoldItem().test(before.get(slot))) {
                Optional<Plan> result = planWithMold(inventory, before, available, ordered, output, slot);
                if (result.isPresent()) {
                    return result;
                }
            }
        }
        return Optional.empty();
    }

    private static int countCandidates(Ingredient ingredient, List<ItemStack> stacks, int[] available) {
        int count = 0;
        for (int slot = 0; slot < available.length; slot++) {
            if (available[slot] > 0 && ingredient.test(stacks.get(slot))) {
                count++;
            }
        }
        return count;
    }

    private static Optional<Plan> planWithMold(InventoryHandler inventory, List<ItemStack> before, int[] available,
                                              List<Ingredient> ingredients, ItemStack output, int moldSlot) {
        int[] counts = available.clone();
        if (moldSlot >= 0) {
            counts[moldSlot]--;
        }
        int[] assignments = new int[ingredients.size()];
        Arrays.fill(assignments, -1);
        return assign(inventory, before, counts, ingredients, assignments, 0, output, moldSlot);
    }

    private static Optional<Plan> assign(InventoryHandler inventory, List<ItemStack> before, int[] available,
                                         List<Ingredient> ingredients, int[] assignments, int ingredientIndex,
                                         ItemStack output, int moldSlot) {
        if (ingredientIndex == ingredients.size()) {
            return finishPlan(inventory, before, assignments, output, moldSlot);
        }
        Ingredient ingredient = ingredients.get(ingredientIndex);
        for (int slot = 0; slot < available.length; slot++) {
            if (available[slot] > 0 && ingredient.test(before.get(slot))) {
                available[slot]--;
                assignments[ingredientIndex] = slot;
                Optional<Plan> result = assign(inventory, before, available, ingredients, assignments,
                        ingredientIndex + 1, output, moldSlot);
                available[slot]++;
                if (result.isPresent()) {
                    return result;
                }
            }
        }
        return Optional.empty();
    }

    private static Optional<Plan> finishPlan(InventoryHandler inventory, List<ItemStack> before, int[] assignments,
                                             ItemStack output, int moldSlot) {
        List<ItemStack> after = new ArrayList<>();
        before.forEach(stack -> after.add(stack.copy()));
        List<ItemStack> remainders = new ArrayList<>();
        for (int slot : assignments) {
            ItemStack ingredient = before.get(slot).copy();
            ingredient.setCount(1);
            if (ingredient.hasCraftingRemainingItem()) {
                remainders.add(ingredient.getCraftingRemainingItem());
            }
            after.get(slot).shrink(1);
        }
        if (!insert(inventory, after, output)) {
            return Optional.empty();
        }
        for (ItemStack remainder : remainders) {
            if (!insert(inventory, after, remainder)) {
                return Optional.empty();
            }
        }
        return Optional.of(new Plan(before, after, moldSlot));
    }

    private static boolean insert(InventoryHandler inventory, List<ItemStack> slots, ItemStack toInsert) {
        int remaining = toInsert.getCount();
        // Fill existing stacks before opening empty slots. Never invoke overflow/void upgrades during simulation.
        for (int pass = 0; pass < 2 && remaining > 0; pass++) {
            for (int slot = 0; slot < slots.size() && remaining > 0; slot++) {
                ItemStack existing = slots.get(slot);
                if ((pass == 0) == existing.isEmpty() || !inventory.isSlotAccessible(slot) || inventory.isInfinite(slot)
                        || !inventory.isItemValid(slot, toInsert)
                        || !existing.isEmpty() && !ItemHandlerHelper.canItemStacksStack(existing, toInsert)) {
                    continue;
                }
                int capacity = Math.min(inventory.getSlotLimit(slot), inventory.getStackLimit(slot, toInsert));
                int accepted = Math.min(remaining, Math.max(0, capacity - existing.getCount()));
                if (accepted > 0) {
                    if (existing.isEmpty()) {
                        ItemStack inserted = toInsert.copy();
                        inserted.setCount(accepted);
                        slots.set(slot, inserted);
                    } else {
                        existing.grow(accepted);
                    }
                    remaining -= accepted;
                }
            }
        }
        return remaining == 0;
    }

    public record Plan(List<ItemStack> before, List<ItemStack> after, int moldSlot) {}
}
