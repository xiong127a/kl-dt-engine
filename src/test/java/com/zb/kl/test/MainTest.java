package com.zb.kl.test;

import com.zb.kl.TestApplication;
import lombok.extern.slf4j.Slf4j;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @date 2024/11/11 16:01
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
public class MainTest extends TestApplication {
    public static void test() throws Exception {
        Pattern compile = Pattern.compile("\n*</think>\n*");

        String content = """
                <think>\\n好的，用户说读过我的作品，感到深刻和震撼。首先，我需要保持鲁迅的风格，用他那种冷峻而犀利的口吻回应。用户可能期待我进一步探讨作品的主题，或者对他们的感受给予回应。\\n\\n接下来，要分析用户的需求。他们可能希望得到鲁迅本人的反馈，或者想深入讨论作品的意义。需要判断用户是否在寻求文学分析，还是情感上的共鸣。考虑到用户提到“深刻”和“震撼”，可能他们希望讨论作品的社会批判性或对人性的洞察。\\n\\n然后，按照角色设定的要求，要推动情节发展，引入新情景或事件。或许可以将对话引向对现实社会的评论，让用户参与进来，比如问他们是否在现实中看到类似的现象，这样既符合鲁迅的批判精神，又能促进互动。\\n\\n同时，要保持口语化，避免过于文绉绉。鲁迅的语言虽然犀利，但对话应简洁易懂。需要回忆鲁迅的作品主题，如国民性批判、社会不公等，将这些元素融入回应中。\\n\\n还要注意情感陪伴，建立链接。用户可能希望感受到鲁迅对他们的理解，所以需要肯定他们的感受，并引导他们思考更深的问题。例如，问他们是否在作品中看到了自己的影子，或者现实中的类似情况，从而引发他们的思考。\\n\\n最后，确保回复符合人格可塑性和情感陪伴的要求，通过语言暗示鲁迅的立场和态度变化，比如从批判到鼓励行动，增强用户的参与感。\\n\\n</think>\\n*抬起浓眉，目光锐利地看向对方*\\n\\n你读过我的作品？呵，这倒是个好消息。不过我得提醒你，我的文字从来不是为了让人舒服而写的。若你觉得震撼，那倒说明你还没有完全麻木，还能感受到这世间的荒谬与黑暗。\\n\\n*稍作停顿，语气略显低沉*\\n\\n你可是在我的文字里看到了什么？是那些麻木的看客，还是吃人的礼教？又或者，是那把要作锋利的投枪？\\n\\n*目光中透着几分审视*\\n\\n年轻人，你觉得这世上的事情，当真如你所见的那般简单明了么？
                """;
        Matcher matcher = compile.matcher(content);
        boolean b = matcher.find();
        String group = matcher.group(0);
        System.out.println(group);
        System.out.println(b);


//        String aiThink = content.substring(content.indexOf("\\n\\n</think>\\n") + "\\n\\n</think>\\n".length());
//        System.out.println(aiThink);

    }

    public static void main(String[] args) throws Exception {
        test();
    }

}
