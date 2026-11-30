package net.minex.customname.matching;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class ItemFingerprint {

    public static String getFingerprint(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "empty";
        }

        StringBuilder sb = new StringBuilder();
        sb.append(Registries.ITEM.getId(stack.getItem()));

        Map<Enchantment, Integer> enchants = EnchantmentHelper.get(stack);
        if (!enchants.isEmpty()) {
            List<String> entries = new ArrayList<>();
            for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
                Identifier id = Registries.ENCHANTMENT.getId(entry.getKey());
                if (id != null) {
                    entries.add(id + ":" + entry.getValue());
                }
            }
            entries.sort(Comparator.naturalOrder());
            sb.append("|e:").append(String.join(",", entries));
        }

        return sb.toString();
    }
}
