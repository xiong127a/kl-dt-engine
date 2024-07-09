package com.zb.kl.vvl;

import com.zb.kl.kldtmetadata.metadata.TwinningDefinition;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * .
 *
 * @author qianyue
 * @since 2024-02-27
 */
public class ValidUtilTest {

    public static void main(String[] args) {
        System.out.println("main test.");
    }

    @Test
    public void testDefinition() {
        //        Field[] fields = TwinningDefinition.class.getDeclaredFields();
        List<Field> list = new ArrayList<>();
        Class<?> clazz = TwinningDefinition.class;
        while (clazz != Object.class) {
            Field[] fields = clazz.getDeclaredFields();
            list.addAll(Arrays.asList(fields));
            clazz = clazz.getSuperclass();
        }
        for (Field f : list) {
//            System.out.println(Modifier.toString(f.getModifiers()) + " " + f.getType().getTypeName());
            Type type2 = f.getType();
            Type type = f.getGenericType();
//            Type type = f.getType().getGenericSuperclass();
            if (type instanceof ParameterizedType) {
                System.out.println(((ParameterizedType) type).getActualTypeArguments()[0]);
//            } else if (type instanceof Class) {
//                System.out.println("--");
//                type = ((Class<?>) type).getGenericSuperclass();
//                System.out.println(((ParameterizedType) type).getActualTypeArguments()[0]);
//                System.out.println(((ParameterizedType) type).getActualTypeArguments()[0]);
            }
            System.out.println(f);
        }
    }
}
