package com.zb.kl.vvl;

import com.zb.kl.handlers.DroolsServiceHandler;
import com.zb.kl.kldtmetadata.types.DataSet;
import com.zb.kl.kldtskeleton.handlers.IServiceHandler;
import org.junit.Test;

/**
 * .
 *
 * @author qianyue
 * @since 2024-02-27
 */
public class DroolsTest {

    /**
     * 规则执行器测试
     */
    @Test
    public void testDrools() {
        try {
            //IServiceHandler handler = DroolsServiceHandler.class.newInstance();
            IServiceHandler handler = DroolsServiceHandler.class.getDeclaredConstructor().newInstance();

            DataSet dataSet = (DataSet) handler.processService(null, null);
            assert (dataSet == null);
        } catch (Exception e) {
            System.out.println();
        }
    }

    //测试drools
    /*droolsContent = "package rules\n" +
            "\n" +
            "import java.util.Map\n" +
            "import java.util.Date\n" +
            "import org.slf4j.Logger\n" +
            "import org.slf4j.LoggerFactory\n" +
            "import com.zb.kl.kldtcommons.entity.dto.RuleObject\n" +
            "import com.zb.kl.kldtcommons.entity.dto.RuleResult\n" +
            "import com.zb.kl.kldtcommons.utils.DroolsUtil\n" +
            "\n" +
            "declare Param\n" +
            "    demo_twin_flightPath_height: String \n" +
            "\t\n" +
            "end\n" +
            "\n" +
            "rule rule_name\n" +
            "    when\n" +
            "        p: Map()\n" +
            "        obj: RuleObject()\n" +
            "        param: Param(DroolsUtil.parseDouble(obj.params(\"demo_twin_flightPath_height\"))  >  100 )\n" +
            "        log: Logger()\n" +
            "        r: RuleResult()\n" +
            "    then\n" +
            "        p.clear();\n" +
            "        p.put(\"demo_twin_flightPath_latitude\",8888);p.put(\"demo_twin_flightPath_longitude\",9999);\n" +
            "        r.setData(p);\n" +
            "end";*/

}
