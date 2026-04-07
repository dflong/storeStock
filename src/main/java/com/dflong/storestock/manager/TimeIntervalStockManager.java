package com.dflong.storestock.manager;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 时间区间车辆库存管理：
 * 时间区间为 [startTime, endTime)，startTime 为闭区间端点，endTime 为开区间端点。
 */
@Service
public class TimeIntervalStockManager {

    /**
     * key: 区间起始时间
     * value: 从该时间点开始直到下一个 key（或无穷大）之间的库存数量
     *
     * 示例：
     *   0 -> 3
     *   10 -> 5
     * 表示:
     *   [0, 10) 库存为 3
     *   [10, +∞) 库存为 5
     *
     * 若某一时间段不存在 key，则默认库存为 0。
     */

    /**
     * 新增库存：在 [startTime, endTime) 区间内增加 stock 数量的库存。
     */
    public String addStock(String stockNumInterval, int startTime, int endTime, int stock) {
        TreeMap<Integer, Integer> segments = toSegments(stockNumInterval);

        ensureKey(segments, startTime);
        ensureKey(segments, endTime);

        NavigableMap<Integer, Integer> sub = segments.subMap(startTime, true, endTime, false);
        List<Integer> keys = new ArrayList<>(sub.keySet());
        for (Integer key : keys) {
            int old = segments.get(key);
            segments.put(key, old + stock);
        }

        mergeNeighbors(segments);

        return toStockNum(segments);
    }


    /**
     * 查询在 [startTime, endTime) 区间内，是否始终至少有 stock 数量的库存。
     */
    public boolean isStockEnough(String stockNumInterval, int startTime, int endTime, int stock) {
        TreeMap<Integer, Integer> segments = toSegments(stockNumInterval);

        ensureKey(segments, startTime);
        ensureKey(segments, endTime);

        NavigableMap<Integer, Integer> sub = segments.subMap(startTime, true, endTime, false);
        for (Map.Entry<Integer, Integer> entry : sub.entrySet()) {
            if (entry.getValue() < stock) {
                return false;
            }
        }
        return true;
    }

    /**
     * 库存扣减：在 [startTime, endTime) 区间内扣减 stock 数量的库存。
     * 若区间内任意一点库存不足，则不做任何修改并返回 false。
     */
    public String deductStock(String stockNumInterval, int startTime, int endTime, int stock) {
        if (!isStockEnough(stockNumInterval, startTime, endTime, stock)) {
            return null;
        }

        TreeMap<Integer, Integer> segments = toSegments(stockNumInterval);

        ensureKey(segments, startTime);
        ensureKey(segments, endTime);

        NavigableMap<Integer, Integer> sub = segments.subMap(startTime, true, endTime, false);
        List<Integer> keys = new ArrayList<>(sub.keySet());
        for (Integer key : keys) {
            int old = segments.get(key);
            if (stock <= old) {
                segments.put(key, old - stock);
            }
        }

        mergeNeighbors(segments);
        return toStockNum(segments);
    }

    /**
     * 删除区间库存：将 [startTime, endTime) 区间内的库存全部清零。
     */
    public void deleteStock(String stockNumInterval, int startTime, int endTime) {
        TreeMap<Integer, Integer> segments = toSegments(stockNumInterval);

        ensureKey(segments, startTime);
        ensureKey(segments, endTime);

        NavigableMap<Integer, Integer> sub = segments.subMap(startTime, true, endTime, false);
        List<Integer> keys = new ArrayList<>(sub.keySet());
        for (Integer key : keys) {
            segments.put(key, 0);
        }

        mergeNeighbors(segments);
    }

    /**
     * 确保在给定时间点 time 存在一个明确的区间起点。
     * 若不存在，则根据前一个区间的库存值（或 0）插入一个新的 key。
     */
    private void ensureKey(TreeMap<Integer, Integer> segments, int day) {
        if (segments.containsKey(day)) {
            return;
        }
        Map.Entry<Integer, Integer> floor = segments.floorEntry(day);
        int value = (floor == null) ? 0 : floor.getValue();
        segments.put(day, value);
    }

    /**
     * 合并相邻且库存值相同的区间，保持 segments 尽量简洁。
     */
    private void mergeNeighbors(TreeMap<Integer, Integer> segments) {
        if (segments.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<Integer, Integer>> it = segments.entrySet().iterator();
        Map.Entry<Integer, Integer> prev = it.next();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> cur = it.next();
            if (Objects.equals(prev.getValue(), cur.getValue())) {
                it.remove();
            } else {
                prev = cur;
            }
        }
    }

    /**
     * String型库存转map
     */
    public TreeMap<Integer, Integer> toSegments(String stockNumInterval) {
        TreeMap<Integer, Integer> segments = new TreeMap<>(new Comparator<Integer>() {
            @Override
            public int compare(Integer o1, Integer o2) {
                return o1 - o2;
            }
        });

        if (stockNumInterval != null) {
            String[] stockNumArr = stockNumInterval.split(",");
            for (String stockNum : stockNumArr) {
                String[] dayAndStockNum = stockNum.split("_");
                segments.put(Integer.parseInt(dayAndStockNum[0]), Integer.parseInt(dayAndStockNum[1]));
            }
        }

        return segments;
    }

    /**
     * map型库存转String
     */
    public String toStockNum(TreeMap<Integer, Integer> segments) {
        if (segments.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        Iterator<Map.Entry<Integer, Integer>> it = segments.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> cur = it.next();
            sb.append(cur.getKey()).append("_").append(cur.getValue());
            if (it.hasNext()) {
                sb.append(",");
            }
        }

        return sb.toString();
    }
}

