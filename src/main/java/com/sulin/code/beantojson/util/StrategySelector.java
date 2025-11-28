package com.sulin.code.beantojson.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

public class StrategySelector<T, F> {
    private T param;
    private Function<T,F> buildCommonResult;
    private final List<Entry> strategyList = new ArrayList<>();


    public static <T, F> StrategySelector<T, F> init(T param, Function<T,F> buildCommonResult) {
        StrategySelector<T, F> selector = new StrategySelector<>();
        selector.setParam(param);
        selector.setBuildCommonResult(buildCommonResult);
        return selector;
    }

    public StrategySelector<T, F> register(Predicate<T> predicate, BiFunction<T, F, F> func) {
        strategyList.add(new Entry(predicate, func));
        return this;
    }

    public F execute() {
        for (Entry entry : strategyList) {
            if (entry.predicate.test(param)) {
                return entry.func.apply(param, buildCommonResult.apply(param));
            }
        }
        return null;
    }




    class Entry {
        public Predicate<T> predicate;
        public BiFunction<T, F, F> func;

        public Entry(Predicate<T> predicate, BiFunction<T, F, F> func) {
            this.predicate = predicate;
            this.func = func;
        }
    }



    public T getParam() {
        return param;
    }

    public void setParam(T param) {
        this.param = param;
    }

    public Function<T, F> getBuildCommonResult() {
        return buildCommonResult;
    }

    public void setBuildCommonResult(Function<T, F> buildCommonResult) {
        this.buildCommonResult = buildCommonResult;
    }
}
