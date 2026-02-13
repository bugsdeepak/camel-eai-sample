package com.example.eai;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

/**
 * Apache Camel EAI Sample - Order Processing Integration
 * 
 * This route demonstrates common Enterprise Application Integration patterns:
 * - Content-Based Router
 * - Message Translator
 * - Splitter
 * - Enricher
 * - Dead Letter Channel
 */
@Component
public class OrderIntegrationRoute extends RouteBuilder {

    @Override
    public void configure() throws Exception {
        
        // Error handling - Dead Letter Channel pattern
        errorHandler(deadLetterChannel("jms:queue:error.orders")
            .maximumRedeliveries(3)
            .redeliveryDelay(5000)
            .useExponentialBackOff()
            .logStackTrace(true));

        // Route 1: File-based Order Intake
        from("file:input/orders?noop=true")
            .routeId("file-order-intake")
            .log("Received order file: ${header.CamelFileName}")
            
            // Message Translator - Convert CSV to JSON
            .unmarshal().csv()
            .process(exchange -> {
                // Custom transformation logic
                exchange.getIn().setHeader("OrderSource", "FILE");
            })
            
            // Send to main processing queue
            .to("direct:processOrder");

        // Route 2: REST API Order Intake
        from("rest:post:/orders")
            .routeId("rest-order-intake")
            .log("Received order via REST API")
            .setHeader("OrderSource", constant("REST"))
            .unmarshal().json(JsonLibrary.Jackson)
            .to("direct:processOrder");

        // Route 3: Main Order Processing
        from("direct:processOrder")
            .routeId("main-order-processing")
            .log("Processing order from source: ${header.OrderSource}")
            
            // Content Enricher - Add customer details
            .enrich("direct:enrichWithCustomerData", (original, resource) -> {
                // Merge customer data into order
                original.getIn().setHeader("CustomerEnriched", true);
                return original;
            })
            
            // Content-Based Router - Route based on order type
            .choice()
                .when(simple("${body[orderType]} == 'PRIORITY'"))
                    .log("Priority order detected")
                    .to("jms:queue:priority.orders")
                .when(simple("${body[totalAmount]} > 1000"))
                    .log("High-value order detected")
                    .to("jms:queue:highvalue.orders")
                .otherwise()
                    .to("jms:queue:standard.orders")
            .end()
            
            // Recipient List - Send notifications to multiple channels
            .multicast()
                .to("direct:sendEmail", "direct:updateInventory", "direct:notifyWarehouse");

        // Route 4: Batch Processing with Splitter
        from("file:input/batch?noop=true")
            .routeId("batch-order-processing")
            .log("Processing batch file: ${header.CamelFileName}")
            .unmarshal().json(JsonLibrary.Jackson)
            
            // Splitter pattern - Process each order individually
            .split(simple("${body.orders}"))
                .streaming()
                .parallelProcessing()
                .log("Processing individual order: ${body[orderId]}")
                .to("direct:processOrder")
            .end();

        // Route 5: Customer Data Enrichment Service
        from("direct:enrichWithCustomerData")
            .routeId("customer-enrichment")
            .log("Enriching order with customer data")
            .setBody(constant("{ \"customerId\": \"12345\", \"customerName\": \"John Doe\", \"tier\": \"GOLD\" }"))
            .unmarshal().json(JsonLibrary.Jackson);

        // Route 6: Email Notification
        from("direct:sendEmail")
            .routeId("email-notification")
            .log("Sending email notification for order")
            .to("smtp://mail.example.com?subject=Order Confirmation");

        // Route 7: Inventory Update
        from("direct:updateInventory")
            .routeId("inventory-update")
            .log("Updating inventory system")
            .marshal().json()
            .to("http://inventory-service/api/update");

        // Route 8: Warehouse Notification
        from("direct:notifyWarehouse")
            .routeId("warehouse-notification")
            .log("Notifying warehouse for order fulfillment")
            .to("jms:queue:warehouse.notifications");

        // Route 9: Order Status Polling (Aggregator pattern)
        from("jms:queue:order.status.updates")
            .routeId("order-status-aggregator")
            .aggregate(header("orderId"), (oldExchange, newExchange) -> {
                // Aggregate status updates for same order
                if (oldExchange == null) {
                    return newExchange;
                }
                return newExchange; // Keep latest status
            })
            .completionSize(3)
            .completionTimeout(10000)
            .log("Aggregated status for order: ${header.orderId}")
            .to("direct:finalizeOrder");

        // Route 10: Order Finalization
        from("direct:finalizeOrder")
            .routeId("order-finalization")
            .log("Finalizing order: ${header.orderId}")
            .marshal().json()
            .to("mongodb:orderDatabase?collection=completedOrders&operation=insert");

        // Route 11: Scheduled Cleanup (Timer-based)
        from("timer://cleanupTimer?period=3600000")
            .routeId("scheduled-cleanup")
            .log("Running scheduled cleanup task")
            .to("sql:DELETE FROM orders WHERE status='COMPLETED' AND processed_date < DATE_SUB(NOW(), INTERVAL 30 DAY)");
    }
}
