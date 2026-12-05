package com.vomiter.scorchedbackpacks.upgrade.press;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import top.ribs.scguns.client.screen.MechanicalPressRecipe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class PressCrafting {
    private static final int NO_MOLD_SLOT = -1;

    private PressCrafting() {}

    public static boolean craft(InventoryHandler inventory, MechanicalPressRecipe recipe, Level level) {
        Optional<CraftingPlan> craftingPlan = findCraftingPlan(inventory, recipe, level);
        if (craftingPlan.isEmpty()) {
            return false;
        }
        CraftingPlan selectedPlan = craftingPlan.get();
        if (!matchesOriginalInventory(inventory, selectedPlan.originalStacks())) {
            return false;
        }
        damageReservedMold(selectedPlan, level);
        applyCraftingResult(inventory, selectedPlan);
        return true;
    }

    public static Optional<CraftingPlan> findCraftingPlan(InventoryHandler inventory,
                                                         MechanicalPressRecipe recipe, Level level) {
        ItemStack output = recipe.getResultItem(level.registryAccess());
        List<Ingredient> requiredIngredients = recipe.getIngredients();
        if (output.isEmpty() || requiredIngredients.isEmpty() || requiredIngredients.size() > 3) {
            return Optional.empty();
        }
        return new CraftingSearch(inventory, requiredIngredients, output).findPlan(recipe);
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

    private static void damageReservedMold(CraftingPlan craftingPlan, Level level) {
        if (craftingPlan.moldSlot() == NO_MOLD_SLOT) {
            return;
        }
        ItemStack moldStack = craftingPlan.resultingStacks().get(craftingPlan.moldSlot());
        if (moldStack.isDamageableItem() && moldStack.hurt(1, level.random, null)) {
            moldStack.shrink(1);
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

    private static final class CraftingSearch {
        private final InventoryHandler inventory;
        private final List<ItemStack> originalStacks;
        private final int[] extractableCounts;
        private final List<Ingredient> orderedIngredients;
        private final int[] ingredientSlots;
        private final ItemStack output;

        private CraftingSearch(InventoryHandler inventory, List<Ingredient> requiredIngredients, ItemStack output) {
            this.inventory = inventory;
            this.output = output;
            originalStacks = new ArrayList<>(inventory.getSlots());
            extractableCounts = new int[inventory.getSlots()];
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
            orderedIngredients = new ArrayList<>(requiredIngredients);
            // Preserve narrow-first matching and backtracking for overlapping ingredients.
            orderedIngredients.sort(Comparator.comparingInt(this::countMatchingSlots));
            ingredientSlots = new int[orderedIngredients.size()];
        }

        private Optional<CraftingPlan> findPlan(MechanicalPressRecipe recipe) {
            if (!recipe.requiresMold()) {
                return findIngredientAssignment(0, NO_MOLD_SLOT);
            }
            for (int moldSlot = 0; moldSlot < extractableCounts.length; moldSlot++) {
                if (extractableCounts[moldSlot] > 0 && recipe.getMoldItem().test(originalStacks.get(moldSlot))) {
                    Optional<CraftingPlan> craftingPlan = findPlanWithReservedMold(moldSlot);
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

        private Optional<CraftingPlan> findPlanWithReservedMold(int moldSlot) {
            // Reserve one mold so it cannot also be consumed as an ingredient.
            extractableCounts[moldSlot]--;
            Optional<CraftingPlan> craftingPlan = findIngredientAssignment(0, moldSlot);
            extractableCounts[moldSlot]++;
            return craftingPlan;
        }

        private Optional<CraftingPlan> findIngredientAssignment(int ingredientIndex, int moldSlot) {
            //if all ingredients are assigned correctly
            if (ingredientIndex == orderedIngredients.size()) {
                return simulateCraftingResult(moldSlot);
            }
            Ingredient requiredIngredient = orderedIngredients.get(ingredientIndex);

            //try to find valid arrangement
            for (int slot = 0; slot < extractableCounts.length; slot++) {
                if (extractableCounts[slot] <= 0 || !requiredIngredient.test(originalStacks.get(slot))) {
                    continue;
                }
                //if the nth ingredient slot is determined, occupy 1 item of that slot
                extractableCounts[slot]--;
                ingredientSlots[ingredientIndex] = slot;

                //try to find valid slot for (n+1)th ingredient
                //this recursive call continues until ingredientIndex == orderedIngredients.size()
                //or assignment fails at any ingredientIndex
                Optional<CraftingPlan> craftingPlan = findIngredientAssignment(ingredientIndex + 1, moldSlot);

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
        private Optional<CraftingPlan> simulateCraftingResult(int moldSlot) {
            SimulatedInventory simulatedInventory = new SimulatedInventory(inventory, originalStacks);
            List<ItemStack> craftingRemainders = consumeAssignedIngredients(simulatedInventory);
            if (!simulatedInventory.tryInsert(output)) {
                return Optional.empty();
            }
            for (ItemStack craftingRemainder : craftingRemainders) {
                //if anything is unable to be inserted into the inventory, cancel this crafting
                if (!simulatedInventory.tryInsert(craftingRemainder)) {
                    return Optional.empty();
                }
            }
            // Capacity is checked before mold damage.
            return Optional.of(new CraftingPlan(originalStacks, simulatedInventory.stacks, moldSlot));
        }

        private List<ItemStack> consumeAssignedIngredients(SimulatedInventory simulatedInventory) {
            List<ItemStack> craftingRemainders = new ArrayList<>();
            for (int ingredientSlot : ingredientSlots) {
                ItemStack consumedStack = originalStacks.get(ingredientSlot).copy();
                consumedStack.setCount(1);
                if (consumedStack.hasCraftingRemainingItem()) {
                    craftingRemainders.add(consumedStack.getCraftingRemainingItem());
                }
                if (!inventory.isInfinite(ingredientSlot)) {
                    simulatedInventory.stacks.get(ingredientSlot).shrink(1);
                }
            }
            return craftingRemainders;
        }
    }

    private static final class SimulatedInventory {
        private final InventoryHandler inventory;
        private final List<ItemStack> stacks;

        private SimulatedInventory(InventoryHandler inventory, List<ItemStack> originalStacks) {
            this.inventory = inventory;
            stacks = new ArrayList<>(originalStacks.size());
            originalStacks.forEach(stack -> stacks.add(stack.copy()));
        }

        private boolean tryInsert(ItemStack stackToInsert) {
            int remainingCount = mergeIntoExistingStacks(stackToInsert);
            remainingCount = fillEmptySlots(stackToInsert, remainingCount);
            return remainingCount == 0;
        }

        private int mergeIntoExistingStacks(ItemStack stackToInsert) {
            int remainingCount = stackToInsert.getCount();
            for (int slot = 0; slot < stacks.size() && remainingCount > 0; slot++) {
                ItemStack existingStack = stacks.get(slot);
                if (existingStack.isEmpty() || !canInsertIntoSlot(slot, stackToInsert)) {
                    continue;
                }
                if (!ItemHandlerHelper.canItemStacksStack(existingStack, stackToInsert)) {
                    continue;
                }
                int acceptedCount = getAcceptedCount(slot, stackToInsert, remainingCount);
                if (acceptedCount > 0) {
                    existingStack.grow(acceptedCount);
                    remainingCount -= acceptedCount;
                }
            }
            return remainingCount;
        }

        private int fillEmptySlots(ItemStack stackToInsert, int remainingCount) {
            for (int slot = 0; slot < stacks.size() && remainingCount > 0; slot++) {
                if (!stacks.get(slot).isEmpty() || !canInsertIntoSlot(slot, stackToInsert)) {
                    continue;
                }
                int acceptedCount = getAcceptedCount(slot, stackToInsert, remainingCount);
                if (acceptedCount > 0) {
                    ItemStack insertedStack = stackToInsert.copy();
                    insertedStack.setCount(acceptedCount);
                    stacks.set(slot, insertedStack);
                    remainingCount -= acceptedCount;
                }
            }
            return remainingCount;
        }

        private boolean canInsertIntoSlot(int slot, ItemStack stackToInsert) {
            return inventory.isSlotAccessible(slot)
                    && !inventory.isInfinite(slot)
                    && inventory.isItemValid(slot, stackToInsert);
        }

        private int getAcceptedCount(int slot, ItemStack stackToInsert, int remainingCount) {
            int slotCapacity = Math.min(inventory.getSlotLimit(slot), inventory.getStackLimit(slot, stackToInsert));
            int freeSpace = Math.max(0, slotCapacity - stacks.get(slot).getCount());
            return Math.min(remainingCount, freeSpace);
        }
    }

    public record CraftingPlan(List<ItemStack> originalStacks, List<ItemStack> resultingStacks, int moldSlot) {}
}
