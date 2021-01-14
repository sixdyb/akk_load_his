package com.navi.akkaload.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;

import java.util.*;

/**
 * @Author: TanLiang
 * @Description:
 * @Date: Created in 09:22 2018-11-07
 */
@Slf4j
public class Json2XmlStrUtil {

    public static void main(String[] args) {
        String json = "{\"evt_timestamp\":\"2019-01-28 10:41:29\",\"evt_usr\":null,\"id\":{\"mtrl_cate\":\"MASK\",\"mtrl_prod_id_fk\":\"101RV017N11\",\"wo_id_fk\":\"LT190124A1\"},\"mtrl_use_qty\":\"111\",\"ope_evt_name\":\"ApppnloutService\",\"ope_evt_no\":\"c303ac96fd38b3e8\",\"ope_evt_node\":\"192.168.137.1\",\"ope_evt_usr\":\"DESKTOP-DNI6D45\",\"ope_tbl_name\":\"RET_WO_BOM\",\"operation\":\"UPDATE\",\"pv_unq_seq_id\":\"57YM8UXB262X7ARK5H2IE351N\",\"sta_time_d\":43493.44547950231,\"unq_seq_id\":\"98NZE7HY0W1TV8KWFVDK0ACRW\"}";
        String s = jsonToXml(json);
        System.out.println(s);
    }

    public static String parseStr2Obj(String jsonMessage) {
        String s = jsonToXml(jsonMessage);
        return s;
        /*List<JSONObject> jsonObject2List = new ArrayList<>();
        if (StringUtils.startsWith(jsonMessage, "{")) {
            jsonObject2List.add(JSONObject.fromObject(jsonMessage));
        } else if (StringUtils.startsWith(jsonMessage, "[")) {
            JSONArray jsonArray = JSONArray.fromObject(jsonMessage);
            int size = jsonArray.size();
            for (int i = 0; i < size; i++) {
                jsonObject2List.add(jsonArray.getJSONObject(i));
            }
        }
        String json2Xml = json2Xml(jsonObject2List, "table");
        return json2Xml;*/
    }

    /*private static String json2Xml(List<JSONObject> jsonList, String rootName){
        String sXml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><transaction>";
        XMLSerializer xmlSerializer = new XMLSerializer();
        xmlSerializer.setTypeHintsEnabled(false);
        xmlSerializer.setRootName(rootName);
        for (JSONObject json : jsonList) {
            try {
                String sContent = xmlSerializer.write(json,"utf-8");
                Document docCon = DocumentHelper.parseText(sContent);
                sXml = sXml  + docCon.getRootElement().asXML();
            } catch (DocumentException e) {
                e.printStackTrace();
            }
        }
        return sXml + "</transaction>";
    }*/

    public static String jsonToXml(String json){
        List<JSONObject> jsonObject2List = new ArrayList<>();
        if (StringUtils.startsWith(json, "{")) {
            jsonObject2List.add(JSON.parseObject(json));
        } else if (StringUtils.startsWith(json, "[")) {
            JSONArray jsonArray = JSONArray.parseArray(json);
            int size = jsonArray.size();
            for (int i = 0; i < size; i++) {
                jsonObject2List.add(jsonArray.getJSONObject(i));
            }
        }
        StringBuffer buffer = new StringBuffer();
        buffer.append("<?xml version=\"1.0\" encoding=\"utf-8\"?><transaction>");
        buffer.append("<trans_cnt>").append(jsonObject2List.size()).append("</trans_cnt>");
        for (JSONObject jsonObject : jsonObject2List) {
            buffer.append("<table>");
            jsonToXmlstr(jsonObject,buffer);
            buffer.append("</table>");
        }
        buffer.append("</transaction>");
        return buffer.toString();

    }
    /**
     * json转str<br>
     * 方 法 名：jsonToXmlstr <br>
     * 创 建 人：h.j <br>
     * 创建时间：2017年5月10日 下午12:02:17 <br>
     * 修 改 人： <br>
     * 修改日期： <br>
     * @param jObj
     * @param buffer
     * @return String
     */
    public static String jsonToXmlstr(JSONObject jObj,StringBuffer buffer ){
        Set<Map.Entry<String, Object>> se = jObj.entrySet();
        for(Iterator<Map.Entry<String, Object>> it = se.iterator(); it.hasNext();) {
            Map.Entry<String, Object> en = it.next();
            if (Optional.ofNullable(en.getValue()).orElse(en.getValue()+"").toString().startsWith("{")) {
                try {
                    JSONObject jsonObjectSon = JSON.parseObject(en.getValue().toString());
                    jsonToXmlstr(jsonObjectSon,buffer);
                } catch (Exception e) {
                    buffer.append("<").append(en.getKey()).append(">")
                            .append(en.getValue())
                            .append("</").append(en.getKey()).append(">");
                }
            } else {
                buffer.append("<").append(en.getKey()).append(">")
                        .append(en.getValue())
                        .append("</").append(en.getKey()).append(">");
            }

        }
        return buffer.toString();
    }



}
