## 《ETL系统AKKA-LOADHIS》

## 一、简介

### 1.1 概述
AKKA-LOADHIS是一个多线程版本的loadhis，只需要简单的配置，开箱即用
### 1.2 特性
- 1、简单：只需修改配置文件
- 2、灵活：配置多种开关，实现不同场景需求
- 3、准确：多细节的异常处理，面对各种异常都能保证数据正确不丢失
### 1.3 环境
- JDK：1.8+
- Servlet/JSP Spec：3.1/2.3
- Tomcat：8.5.x/Jetty9.2.x
- Spring-boot：2.0.x/Spring5.x
- Maven：3+


## 二、快速入门

### 2.1 初始化yml配置文件
打开位于resources下的application.yml文件，结构内容为：

    loadhis:
      pptqueues: 捞取PPT队列，该队列内容只进行插入、更新到PPT表
      ppthisqueues: 捞取PPTHIS队列，该队列内容进行插入、更新PPT表，又进行插入到HIS表
      hisqueues: 捞取HIS队列，该队列内容进行插入HIS表
      errorqueue: 一支error，该队列包含各种出现错误的消息，逐个重新捞取到对应的数据表
      errordiequeue: 一支errordie，该队列包含从error再次捞取错误的消息，可以进行手动重抄
      message: 
          type: XML #JSON || XML 支持MQ中消息为XML或JSON格式
          useunqupdate: true #针对mes需求 为false
          usetimeupdate: false #是否使用时间进行更新，更新数据表时对比字段可为时间或数值类型
        tableconfig:
          proppath: /opt/akka_loadhis/conf/jrep_cf.properties 配置文件位置
          redisconfig: false 使用Redis存储配置信息
        exchange: akka exchange名字


### 2.2 package service
service包主要包含执行捞取的Service，使用所线程，以PPTHIS为例，结构内容为：

    PptHisQueueHandle：捞取MQ内容的actor，捞取后将信息中的表名提取，根据表名创建子actor去执行任务
    PptHisQueueSonHandle：承接上一个actor的内容，主要根据表名初始化JDBC
    QueueGroup：主要配置PPT，HIS，等主线actor
        onTrackQueue：主要配置捞取的消息个数
        loadHisMain：执行handle方法

### 2.3 package history
history包主要包含执行loadhis主逻辑的LoadMainService：

    LoadMainService：
        SubMainProc2：主方法，记录执行记录
        buildSqlByXml：根据表名获取配置文件的配置信息判断该表是属于哪种模式（PPT、PPTHIS、HIS等）
        preparePptHisSql（以PPTHIS为例）：
            distinctSameKey：处理同一批消息中主键相同的数据，只保存最新时间的记录
            distinctDBExistKey：将上一步中的数据和数据库中与该主键相同的记录作对比，保留只比数据库记录新的数据
            send2ErrorQ：任何步骤出现的错误都将放入error，为避免一笔消息包含过多错误记录，error中每笔消息只包含一笔记录

### 2.4 package rest
rest包主要包含web界面的操作：
    
    DealErrorQueueController：
        dealErrorQueue：根据前台传过来的消息数循环执行捞取
    Export2FileController：
        export2file：导出消息队列内容到文件
    ShowStatusController：
        showStatus：显示所配置队列的每个队列的消息笔数