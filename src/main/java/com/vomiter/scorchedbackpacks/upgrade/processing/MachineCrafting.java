package com.vomiter.scorchedbackpacks.upgrade.processing;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

public final class MachineCrafting {
    private static final int NO_TOOL_SLOT = -1;

    private MachineCrafting() {}

    public static boolean craft(InventoryHandler inventory, CraftingPlan selectedPlan, Level level) {
        if (!matchesOriginalInventory(inventory, selectedPlan.originalStacks())) {
            return false;
        }
        damageReservedTool(selectedPlan, level);
        applyCraftingResult(inventory, selectedPlan);
        return true;
    }

    public static Optional<CraftingPlan> findCraftingPlan(InventoryHandler inventory,
                                                         List<Ingredient> ingredients, Assemble outputAssemble) {
        return findCraftingPlan(inventory, ingredients, outputAssemble, Ingredient.EMPTY);
    }

    public static Optional<CraftingPlan> findCraftingPlan(InventoryHandler inventory,
                                                         List<Ingredient> ingredients, Assemble outputAssemble,
                                                         Ingredient tool) {
        if (ingredients.isEmpty()) {
            return Optional.empty();
        }
        return new CraftingSearch(inventory, ingredients, outputAssemble).findPlan(tool);
    }

    private static boolean matchesOriginalInventory(InventoryHandler inventory, List<ItemStack> originalStacks) {
        // Revalidate every slot before the first mutation. Crafting runs on the server thread.
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!ItemStack.matches(inventory.getStackInSlot(slot), originalStacks.get(slot))) {
                return false;
            }
        }
        return true;
    }

    private static void damageReservedTool(CraftingPlan craftingPlan, Level level) {
        if (craftingPlan.toolSlot() == NO_TOOL_SLOT) {
            return;
        }
        ItemStack toolStack = craftingPlan.resultingStacks().get(craftingPlan.toolSlot());
        if (toolStack.isDamageableItem()) {
            toolStack.hurtAndBreak(1, (ServerLevel) level, null, item -> {});
        }
    }

    private static void applyCraftingResult(InventoryHandler inventory, CraftingPlan craftingPlan) {
        // Write only changed slots through the storage's own save/tracking hooks.
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack resultingStack = craftingPlan.resultingStacks().get(slot);
            if (!ItemStack.matches(craftingPlan.originalStacks().get(slot), resultingStack)) {
                inventory.setStackInSlot(slot, resultingStack);
            }
        }
    }

    @FunctionalInterface
    public interface Assemble {
        ItemStack apply(List<ItemStack> ingredients, ItemStack reservedTool);
    }

    private static final class CraftingSearch {
        private final InventoryHandler inventory;
        private final List<ItemStack> originalStacks;
        private final int[] extractableCounts;
        private final List<Ingredient> requiredIngredients;
        private final List<Integer> ingredientSearchOrder;
        private final int[] ingredientSlots;
        private final Assemble assemble;

        private CraftingSearch(InventoryHandler inventory, List<Ingredient> requiredIngredients, Assemble assemble) {
            this.inventory = inventory;
            originalStacks = new ArrayList<>(inventory.getSlots());
            extractableCounts = new int[inventory.getSlots()];
            this.assemble = assemble;
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack originalStack = inventory.getStackInSlot(slot).copy();
                originalStacks.add(originalStack);
                // Virtual and blocked slots cannot supply physical crafting materials.
                if (inventory.isSlotAccessible(slot)) {
                    int requestedCount = inventory.isInfinite(slot)
                            ? requiredIngredients.size() + 1
                            : originalStack.getCount();
                    extractableCounts[slot] = inventory.extractItem(slot, requestedCount, true).getCount();
                }
            }
            this.requiredIngredients = List.copyOf(requiredIngredients);
            // Search narrow ingredients first, but preserve the original recipe indices.
            ingredientSearchOrder = IntStream.range(0, requiredIngredients.size())
                    .boxed()
                    .sorted(Comparator.comparingInt(index -> countMatchingSlots(requiredIngredients.get(index))))
                    .toList();
            ingredientSlots = new int[requiredIngredients.size()];
        }

        private Optional<CraftingPlan> findPlan(Ingredient tool) {
            if (tool.isEmpty()) {
                return findIngredientAssignment(0, NO_TOOL_SLOT);
            }
            for (int toolSlot = 0; toolSlot < extractableCounts.length; toolSlot++) {
                if (extractableCounts[toolSlot] > 0 && tool.test(originalStacks.get(toolSlot))) {
                    Optional<CraftingPlan> craftingPlan = findPlanWithReservedTool(toolSlot);
                    if (craftingPlan.isPresent()) {
                        return craftingPlan;
                    }
                }
            }
            return Optional.empty();
        }

        private int countMatchingSlots(Ingredient requiredIngredient) {
            int matchingSlots = 0;
            for (int slot = 0; slot < extractableCounts.length; slot++) {
                if (extractableCounts[slot] > 0 && requiredIngredient.test(originalStacks.get(slot))) {
                    matchingSlots++;
                }
            }
            return matchingSlots;
        }

        private Optional<CraftingPlan> findPlanWithReservedTool(int toolSlot) {
            // Reserve one tool so it cannot also be consumed as an ingredient.
            extractableCounts[toolSlot]--;
            Optional<CraftingPlan> craftingPlan = findIngredientAssignment(0, toolSlot);
            extractableCounts[toolSlot]++;
            return craftingPlan;
        }

        private Optional<CraftingPlan> findIngredientAssignment(int ingredientIndex, int toolSlot) {
            //if all ingredients are assigned correctly
            if (ingredientIndex == ingredientSearchOrder.size()) {
                return simulateCraftingResult(toolSlot);
            }
            int recipeIngredientIndex = ingredientSearchOrder.get(ingredientIndex);
            Ingredient requiredIngredient = requiredIngredients.get(recipeIngredientIndex);

            //try to find valid arrangement
            for (int slot = 0; slot < extractableCounts.length; slot++) {
                if (extractableCounts[slot] <= 0 || !requiredIngredient.test(originalStacks.get(slot))) {
                    continue;
                }
                //if the nth ingredient slot is determined, occupy 1 item of that slot
                extractableCounts[slot]--;
                ingredientSlots[recipeIngredientIndex] = slot;

                //try to find valid slot for (n+1)th ingredient
                //this recursive call continues until ingredientIndex == ingredientSearchOrder.size()
                //or assignment fails at any ingredientIndex
                Optional<CraftingPlan> craftingPlan = findIngredientAssignment(ingredientIndex + 1, toolSlot);

                //give the occupied one back, so that we can try again in the next for loop if (n+k)th ingredient assignment fails.
                extractableCounts[slot]++;

                //it only isPresent when all assignment are valid
                if (craftingPlan.isPresent()) {
                    return craftingPlan;
                }
            }

            //failed to match
            return Optional.empty();
        }

        //calls when all ingredients are assigned correctly
        private Optional<CraftingPlan> simulateCraftingResult(int toolSlot) {
            SimulatedInventory simulatedInventory = new SimulatedInventory(inventory, originalStacks);
            List<ItemStack> orderedIngredientItems = new ArrayList<>(ingredientSlots.length);
            List<ItemStack> craftingRemainders = consumeAssignedIngredients(simulatedInventory, orderedIngredientItems);
            ItemStack reservedTool = toolSlot == NO_TOOL_SLOT
                    ? ItemStack.EMPTY
                    : originalStacks.get(toolSlot).copyWithCount(1);
            ItemStack output = assemble.apply(orderedIngredientItems, reservedTool);
            if (output.isEmpty() || !simulatedInventory.tryInsert(output)) {
                return Optional.empty();
            }
            for (ItemStack craftingRemainder : craftingRemainders) {
                //if anything is unable to be inserted into the inventory, cancel this crafting
                if (!simulatedInventory.tryInsert(craftingRemainder)) {
                    return Optional.empty();
                }
            }
            // Capacity is checked before tool damage.
            return Optional.of(new CraftingPlan(originalStacks, simulatedInventory.getResultingStacks(), toolSlot));
        }

        private List<ItemStack> consumeAssignedIngredients(SimulatedInventory simulatedInventory,
                                                         List<ItemStack> orderedIngredientItems) {
            List<ItemStack> craftingRemainders = new ArrayList<>();
            for (int ingredientSlot : ingredientSlots) {
                ItemStack consumedStack = originalStacks.get(ingredientSlot).copy();
                consumedStack.setCount(1);
                orderedIngredientItems.add(consumedStack.copy());
                if (consumedStack.hasCraftingRemainingItem()) {
                    craftingRemainders.add(consumedStack.getCraftingRemainingItem());
                }
                if (!inventory.isInfinite(ingredientSlot)) {
                    simulatedInventory.getStackInSlot(ingredientSlot).shrink(1);
                }
            }
            return craftingRemainders;
        }
    }

    private static final class SimulatedInventory extends ItemStackHandler {

        private final InventoryHandler source;

        SimulatedInventory(InventoryHandler source,
                           List<ItemStack> originalStacks) {
            super(originalStacks.size());
            this.source = source;

            for (int slot = 0; slot < getSlots(); slot++) {
                setStackInSlot(slot, originalStacks.get(slot).copy());
            }
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return source.isSlotAccessible(slot)
                    && !source.isInfinite(slot)
                    && source.isItemValid(slot, stack);
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return Math.min(source.getSlotLimit(slot), source.getStackLimit(slot, stack));
        }

        private boolean tryInsert(ItemStack stack) {
            return InventoryHelper
                    .insertIntoInventoryMatchingFirst(stack, this, false)
                    .isEmpty();
        }

        private List<ItemStack> getResultingStacks() {
            return new ArrayList<>(stacks);
        }
    }

    public record CraftingPlan(List<ItemStack> originalStacks, List<ItemStack> resultingStacks, int toolSlot) {}
}
