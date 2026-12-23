-- provider is empty when the parcel was handed to a carrier that is not connected.
ALTER TABLE shipment
    ADD COLUMN provider varchar(20),
    ADD COLUMN failure  varchar(500),
    ALTER COLUMN tracking_code DROP NOT NULL;

-- Carriers may report on a parcel before its order knows the tracking code, so there is no foreign key.
CREATE TABLE shipment_event (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    provider      varchar(20)  NOT NULL,
    event_id      varchar(100) NOT NULL,
    tracking_code varchar(100) NOT NULL,
    status        varchar(20)  NOT NULL,
    place         varchar(200) NOT NULL,
    happened_at   timestamptz  NOT NULL,
    received_at   timestamptz  NOT NULL,
    UNIQUE (provider, event_id)
);

CREATE INDEX idx_shipment_event_parcel ON shipment_event (provider, tracking_code, happened_at);
