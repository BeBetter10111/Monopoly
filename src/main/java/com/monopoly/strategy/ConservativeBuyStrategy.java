package com.monopoly.strategy;

import com.monopoly.interfaces.IBuyStrategy;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.model.tile.RailroadTile;

/**
 * ConservativeBuyStrategy — Strategy Pattern
 *
 * AI chơi thủ, ưu tiên giữ tiền mặt.
 * Chỉ mua khi đủ an toàn, không xây nhà khi gần cạn tiền.
 *
 * SOLID:
 *  - SRP: chỉ chứa logic quyết định mua/xây
 *  - OCP: thêm rule mới không cần sửa class khác
 *  - LSP: thay thế hoàn toàn cho IBuyStrategy
 *  - DIP: AIPlayer inject interface, không biết class cụ thể này
 */
public class ConservativeBuyStrategy implements IBuyStrategy {

    // Luôn giữ ít nhất ngưỡng này sau khi mua
    private static final int SAFETY_BUFFER = 500;

    // Chỉ xây nhà khi balance vượt ngưỡng này
    private static final int BUILD_THRESHOLD = 800;

    // Không mua đất nếu giá > tỉ lệ này so với balance hiện tại
    private static final double MAX_SPEND_RATIO = 0.4;

    /**
     * Logic:
     *  1. Sau khi mua, balance phải còn >= SAFETY_BUFFER
     *  2. Giá mua không được vượt quá 40% balance hiện tại
     *     (trừ khi đã có đất cùng màu — ưu tiên gom đủ bộ)
     *  3. Railroad: chỉ giữ tối đa 3 ga
     */
    @Override
    public boolean shouldBuy(OwnableTile tile, Player player) {
        int price = tile.getPrice();
        if (price <= 0) return false;

        int balanceAfterBuy = player.getBalance() - price;

        // Rule 1: Phải còn đủ buffer sau khi mua
        if (balanceAfterBuy < SAFETY_BUFFER) return false;

        // Rule 3 (ưu tiên): đã có đất cùng màu → mua để gom đủ bộ
        if (tile instanceof PropertyTile pt) {
            boolean nearMonopoly = player.getProperties().stream()
                    .anyMatch(p -> p.getColorGroup().equals(pt.getColorGroup()));
            if (nearMonopoly) return true;
        }

        // Rule 2: Không dốc quá 40% tiền vào một lần mua
        if (price > player.getBalance() * MAX_SPEND_RATIO) return false;

        // Rule 4: Railroad — tối đa 3 ga
        if (tile instanceof RailroadTile) {
            return player.countOwned(RailroadTile.class) < 3;
        }
        return true;
    }

    /**
     *  1. Balance phải > BUILD_THRESHOLD
     *  2. Phải có monopoly (sở hữu đủ cả nhóm màu)
     *  3. Chỉ xây tối đa 2 nhà — không đầu tư quá mức
     *  4. Phải còn đủ buffer sau khi trả tiền xây
     */
    @Override
    public boolean shouldBuildHouse(PropertyTile tile, Player player) {
        if (player.getBalance() <= BUILD_THRESHOLD) return false;
        if (!tile.canBuildHouse()) return false;
        if (tile.getHouses() >= 2) return false;
        return player.getBalance() - tile.getHouseCost() >= SAFETY_BUFFER;
    }

    /** Only bargains: up to 60% of the price (90% if it adds to a colour group), always keeping the buffer. */
    @Override
    public int maxAuctionBid(OwnableTile tile, Player player) {
        double factor = BidHelper.buildsTowardsGroup(tile, player) ? 0.9 : 0.6;
        return BidHelper.cap(tile.getPrice() * factor, player.getBalance() - SAFETY_BUFFER);
    }

    @Override
    public String getName() {
        return "Conservative";
    }

    @Override
    public String toString() {
        return "ConservativeBuyStrategy [buffer=$" + SAFETY_BUFFER
                + ", buildThreshold=$" + BUILD_THRESHOLD
                + ", maxSpendRatio=" + (int) (MAX_SPEND_RATIO * 100) + "%]";
    }
}
