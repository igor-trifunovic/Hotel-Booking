CREATE TABLE hotel_staff (
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    hotel_id BIGINT NOT NULL REFERENCES hotel (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, hotel_id)
);

CREATE INDEX idx_hotel_staff_hotel ON hotel_staff (hotel_id);
