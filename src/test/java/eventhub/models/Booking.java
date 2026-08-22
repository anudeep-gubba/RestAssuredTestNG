package eventhub.models;

// Maps the "Booking" schema returned by the /bookings endpoints.
// Note: "totalPrice" comes back as a JSON STRING (e.g. "300"), verified against the real API.
// "bookingRef" is actually formatted "R-XXXXXX" in practice, not "EVT-XXXXXX" as the docs' example
// implies.
public class Booking {
    private long id;
    private long eventId;
    private Long userId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private int quantity;
    private String totalPrice;
    private String status;
    private String bookingRef;
    private String createdAt;
    private String updatedAt;
    private Event event;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getEventId() { return eventId; }
    public void setEventId(long eventId) { this.eventId = eventId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getTotalPrice() { return totalPrice; }
    public void setTotalPrice(String totalPrice) { this.totalPrice = totalPrice; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getBookingRef() { return bookingRef; }
    public void setBookingRef(String bookingRef) { this.bookingRef = bookingRef; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
}
