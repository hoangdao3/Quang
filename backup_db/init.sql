--
-- PostgreSQL database dump
--

\restrict o6WI7izVrZftrbZdQOc04L5O1xuoDmEg33vNy7XgJyN0m6UjF7JZba5jpjGDXNQ

-- Dumped from database version 17.12
-- Dumped by pg_dump version 17.12

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: uuid-ossp; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS "uuid-ossp" WITH SCHEMA public;


--
-- Name: EXTENSION "uuid-ossp"; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION "uuid-ossp" IS 'generate universally unique identifiers (UUIDs)';


--
-- Name: appointment_status; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.appointment_status AS ENUM (
    'PENDING',
    'CONFIRMED',
    'CANCELLED',
    'COMPLETED',
    'PENDING_PAYMENT',
    'CANCELED'
);


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: appointments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.appointments (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    patient_id uuid NOT NULL,
    doctor_id uuid,
    service_id uuid,
    branch_id uuid NOT NULL,
    appointment_time timestamp(6) with time zone NOT NULL,
    status character varying(255) DEFAULT 'PENDING'::public.appointment_status,
    notes character varying(255),
    price_at_booking numeric(38,2) NOT NULL,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: bill_lines; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.bill_lines (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    bill_id uuid NOT NULL,
    product_id uuid,
    quantity integer NOT NULL,
    unit_price numeric(38,2),
    line_amount numeric(38,2),
    created_at timestamp(6) with time zone DEFAULT now()
);


--
-- Name: bills; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.bills (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    total_amount numeric(38,2) NOT NULL,
    status character varying(255) NOT NULL,
    bill_type character varying(255) NOT NULL,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    patient_id uuid,
    creator_id uuid,
    branch_id uuid NOT NULL,
    currency character varying(255) DEFAULT 'VND'::character varying NOT NULL,
    paid_at timestamp(6) with time zone,
    raw_response text,
    recipient_address character varying(255),
    recipient_name character varying(255),
    recipient_phone character varying(255)
);


--
-- Name: branches; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.branches (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    branch_name character varying(255) NOT NULL,
    address character varying(255),
    phone_number character varying(255),
    is_active boolean DEFAULT true,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: chat_message_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.chat_message_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: chat_message; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.chat_message (
    id bigint DEFAULT nextval('public.chat_message_id_seq'::regclass) NOT NULL,
    room_id bigint NOT NULL,
    sender_id character varying(255) NOT NULL,
    content text,
    message_type character varying(255) DEFAULT 'TEXT'::character varying,
    metadata text,
    created_at timestamp(6) without time zone DEFAULT now(),
    delivered boolean DEFAULT false,
    read boolean DEFAULT false
);


--
-- Name: chat_participant_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.chat_participant_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: chat_participant; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.chat_participant (
    id bigint DEFAULT nextval('public.chat_participant_id_seq'::regclass) NOT NULL,
    room_id bigint NOT NULL,
    user_id character varying(255) NOT NULL,
    role character varying(255),
    joined_at timestamp(6) without time zone DEFAULT now()
);


--
-- Name: chat_room_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.chat_room_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: chat_room; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.chat_room (
    id bigint DEFAULT nextval('public.chat_room_id_seq'::regclass) NOT NULL,
    type character varying(255) NOT NULL,
    created_at timestamp(6) without time zone DEFAULT now()
);


--
-- Name: contact_messages; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.contact_messages (
    id uuid NOT NULL,
    created_at timestamp(6) with time zone,
    email character varying(254) NOT NULL,
    message character varying(4000) NOT NULL,
    name character varying(120) NOT NULL,
    subject character varying(200) NOT NULL
);


--
-- Name: diagnosis_templates; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.diagnosis_templates (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    template_name character varying(255) NOT NULL,
    diagnosis_content text,
    "icd10Code" character varying(50),
    doctor_id uuid NOT NULL,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    icd10code character varying(255)
);


--
-- Name: doctor_profiles; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.doctor_profiles (
    user_id uuid NOT NULL,
    specialty character varying(255),
    degree character varying(255)
);


--
-- Name: inventory; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.inventory (
    product_id uuid NOT NULL,
    branch_id uuid NOT NULL,
    quantity integer DEFAULT 0 NOT NULL,
    expiry_date date,
    last_updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: medical_record_services; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.medical_record_services (
    medical_record_id uuid NOT NULL,
    service_id uuid NOT NULL
);


--
-- Name: medical_records; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.medical_records (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    appointment_id uuid NOT NULL,
    diagnosis text,
    e_signature text,
    is_locked boolean DEFAULT false,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    icd10code character varying(255)
);


--
-- Name: patient_profiles; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.patient_profiles (
    user_id uuid NOT NULL,
    date_of_birth date,
    gender character varying(255),
    address character varying(255),
    allergies character varying(255),
    contraindications character varying(255),
    medical_history character varying(255),
    membership_tier character varying(255) DEFAULT 'STANDARD'::character varying,
    points integer DEFAULT 0
);


--
-- Name: payments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.payments (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    appointment_id uuid,
    amount numeric(38,2) NOT NULL,
    payment_method character varying(255) DEFAULT 'MOMO'::character varying,
    status character varying(255) DEFAULT 'PENDING'::character varying,
    order_id character varying(255),
    transaction_id character varying(255),
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    bill_id uuid,
    paid_at timestamp(6) with time zone,
    raw_response text,
    confirmed_by uuid,
    owner_id uuid,
    purpose character varying(255),
    related_appointment_id uuid,
    submitted_at timestamp(6) with time zone
);


--
-- Name: prescription_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.prescription_items (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    medical_record_id uuid NOT NULL,
    product_id uuid NOT NULL,
    quantity integer NOT NULL,
    dosage character varying(255),
    notes character varying(255),
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: prescription_template_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.prescription_template_items (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    template_id uuid NOT NULL,
    product_id uuid NOT NULL,
    quantity integer NOT NULL,
    dosage character varying(255)
);


--
-- Name: products; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.products (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    product_name character varying(255) NOT NULL,
    description character varying(255),
    price numeric(38,2) NOT NULL,
    is_active boolean DEFAULT true,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    product_type character varying(255),
    category character varying(255),
    image_url text
);


--
-- Name: protocol_services; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.protocol_services (
    protocol_id uuid NOT NULL,
    service_id uuid NOT NULL
);


--
-- Name: protocol_tracking; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.protocol_tracking (
    id uuid NOT NULL,
    completed_sessions integer,
    last_updated_at timestamp(6) with time zone,
    patient_id uuid NOT NULL,
    protocol_service_id uuid NOT NULL,
    start_date timestamp(6) with time zone,
    status character varying(255),
    total_sessions integer NOT NULL,
    CONSTRAINT protocol_tracking_status_check CHECK (((status)::text = ANY (ARRAY[('IN_PROGRESS'::character varying)::text, ('COMPLETED'::character varying)::text])))
);


--
-- Name: protocols; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.protocols (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    protocol_name character varying(255) NOT NULL,
    description text,
    total_sessions integer NOT NULL,
    price numeric(38,2) NOT NULL,
    is_active boolean DEFAULT true,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: reviews; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.reviews (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    appointment_id uuid NOT NULL,
    patient_id uuid NOT NULL,
    rating integer NOT NULL,
    comment text,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    doctor_id uuid,
    service_id uuid NOT NULL,
    CONSTRAINT reviews_rating_check CHECK (((rating >= 1) AND (rating <= 5)))
);


--
-- Name: service_materials; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_materials (
    service_id uuid NOT NULL,
    product_id uuid NOT NULL,
    quantity_consumed integer NOT NULL
);


--
-- Name: services; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.services (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    service_name character varying(255) NOT NULL,
    description character varying(255),
    price numeric(38,2) NOT NULL,
    is_active boolean DEFAULT true,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    id uuid DEFAULT public.uuid_generate_v4() NOT NULL,
    full_name character varying(255) NOT NULL,
    email character varying(255) NOT NULL,
    phone_number character varying(255),
    password_hash character varying(255) NOT NULL,
    role character varying(255) NOT NULL,
    branch_id uuid,
    is_active boolean DEFAULT true,
    created_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp(6) with time zone DEFAULT CURRENT_TIMESTAMP,
    avatar_public_id character varying(255),
    avatar_url character varying(255)
);


--
-- Data for Name: branches; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.branches (id, branch_name, address, phone_number, is_active, created_at, updated_at) FROM stdin;
24f35296-c494-46c5-9dd7-4ec140ac0a82	Chi nhánh mẫu 1	\N	\N	t	2026-12-17 02:32:00.385922+00	2026-12-17 02:32:00.385922+00
2d4c3a25-6f0e-4cb4-8c64-753cb4979dea	Chi nhánh mẫu 2	\N	\N	t	2026-12-17 02:04:37.79418+00	2026-12-17 02:04:37.79418+00
36e145d2-3165-4f51-94e8-651cec663262	Chi nhánh mẫu 3	\N	\N	t	2025-11-16 16:19:59.88997+00	2025-12-10 14:32:04.677605+00
3ba3b1b6-afb5-46e2-8769-65043df571d9	Chi nhánh mẫu 4	\N	\N	t	2025-10-04 17:19:44.407678+00	2025-12-10 14:30:30.675079+00
587a3bb3-acc7-4f96-901f-91d6ea93c480	Chi nhánh mẫu 5	\N	\N	t	2026-12-17 02:16:49.953473+00	2026-12-17 02:16:49.953473+00
649847b6-3def-4a78-bbe1-f480b4bbbfaf	Kho trung tâm mẫu	\N	\N	t	2025-10-01 04:46:26.33198+00	2025-12-10 14:30:29.29478+00
9836f09a-f165-43d1-8ce4-3a61641413b3	Chi nhánh mẫu 7	\N	\N	t	2025-11-10 16:59:49.216947+00	2025-12-10 14:30:31.244138+00
a8df7902-c486-4164-ae33-6c787ed147ce	Chi nhánh mẫu 8	\N	\N	t	2026-12-17 02:02:35.901508+00	2026-12-17 02:02:35.901508+00
f7816c42-9d8c-4ac5-bd89-aea043049ff4	Chi nhánh mẫu 9	\N	\N	t	2025-10-04 15:57:18.316592+00	2025-12-10 14:30:30.121327+00
\.


--
-- Data for Name: inventory; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.inventory (product_id, branch_id, quantity, expiry_date, last_updated_at) FROM stdin;
4c0b79b9-9431-4ebb-8119-e33079e927f9	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-12-04 09:22:01.381551+00
d17e1038-d806-491a-ab11-1fc6cb20d1d7	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
141dbe25-88a7-4219-a680-5cc2601a88cc	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
6e7df233-4a39-4780-86c5-0e9d2cfaba98	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
c133bb4a-fa68-43a6-8871-b12ae3e01128	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
72ea782c-806c-48da-8d1d-5d5c8fea9351	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
bf7c7ee3-d0db-4353-b64b-3fa43c1639ff	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
97f3dd1a-c32a-41a5-9fb6-23062a40ff67	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
4c0b79b9-9431-4ebb-8119-e33079e927f9	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
a1b2c3d4-e5f6-7890-a1b2-c3d4e5f67890	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
b2c3d4e5-f6a7-8901-b2c3-d4e5f6a78901	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
c3d4e5f6-a7b8-9012-c3d4-e5f6a7b89012	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
d4e5f6a7-b8c9-0123-d4e5-f6a7b8c90123	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
e5f6a7b8-c9d0-1234-e5f6-a7b8c9d01234	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
f6a7b8c9-d0e1-2345-f6a7-b8c9d0e12345	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
a7b8c9d0-e1f2-3456-a7b8-c9d0e1f23456	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
b8c9d0e1-f2a3-4567-b8c9-d0e1f2a34567	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
c9d0e1f2-a3b4-5678-c9d0-e1f2a3b45678	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
d0e1f2a3-b4c5-6789-d0e1-f2a3b4c56789	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
e1f2a3b4-c5d6-7890-e1f2-a3b4c5d67890	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
f2a3b4c5-d6e7-8901-f2a3-b4c5d6e78901	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
a3b4c5d6-e7f8-9012-a3b4-c5d6e7f89012	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
b4c5d6e7-f8a9-0123-b4c5-d6e7f8a90123	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
c5d6e7f8-a9b0-1234-c5d6-e7f8a9b01234	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
d6e7f8a9-b0c1-2345-d6e7-f8a9b0c12345	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
e7f8a9b0-c1d2-3456-e7f8-a9b0c1d23456	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
f8a9b0c1-d2e3-4567-f8a9-b0c1d2e34567	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
a9b0c1d2-e3f4-5678-a9b0-c1d2e3f45678	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
b0c1d2e3-f4a5-6789-b0c1-d2e3f4a56789	9836f09a-f165-43d1-8ce4-3a61641413b3	100	\N	2025-11-26 09:11:41.490285+00
d17e1038-d806-491a-ab11-1fc6cb20d1d7	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
141dbe25-88a7-4219-a680-5cc2601a88cc	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
6e7df233-4a39-4780-86c5-0e9d2cfaba98	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
c133bb4a-fa68-43a6-8871-b12ae3e01128	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
72ea782c-806c-48da-8d1d-5d5c8fea9351	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
bf7c7ee3-d0db-4353-b64b-3fa43c1639ff	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
97f3dd1a-c32a-41a5-9fb6-23062a40ff67	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
4c0b79b9-9431-4ebb-8119-e33079e927f9	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
a1b2c3d4-e5f6-7890-a1b2-c3d4e5f67890	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
b2c3d4e5-f6a7-8901-b2c3-d4e5f6a78901	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
c3d4e5f6-a7b8-9012-c3d4-e5f6a7b89012	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
d4e5f6a7-b8c9-0123-d4e5-f6a7b8c90123	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
e5f6a7b8-c9d0-1234-e5f6-a7b8c9d01234	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
f6a7b8c9-d0e1-2345-f6a7-b8c9d0e12345	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
a7b8c9d0-e1f2-3456-a7b8-c9d0e1f23456	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
b8c9d0e1-f2a3-4567-b8c9-d0e1f2a34567	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
c9d0e1f2-a3b4-5678-c9d0-e1f2a3b45678	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
d0e1f2a3-b4c5-6789-d0e1-f2a3b4c56789	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
e1f2a3b4-c5d6-7890-e1f2-a3b4c5d67890	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
f2a3b4c5-d6e7-8901-f2a3-b4c5d6e78901	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
a3b4c5d6-e7f8-9012-a3b4-c5d6e7f89012	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
b4c5d6e7-f8a9-0123-b4c5-d6e7f8a90123	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
c5d6e7f8-a9b0-1234-c5d6-e7f8a9b01234	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
d6e7f8a9-b0c1-2345-d6e7-f8a9b0c12345	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
e7f8a9b0-c1d2-3456-e7f8-a9b0c1d23456	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
f8a9b0c1-d2e3-4567-f8a9-b0c1d2e34567	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
a9b0c1d2-e3f4-5678-a9b0-c1d2e3f45678	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
b0c1d2e3-f4a5-6789-b0c1-d2e3f4a56789	3ba3b1b6-afb5-46e2-8769-65043df571d9	100	\N	2025-11-26 09:15:45.888108+00
d17e1038-d806-491a-ab11-1fc6cb20d1d7	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-10-06 08:24:03.070677+00
141dbe25-88a7-4219-a680-5cc2601a88cc	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-10-21 03:25:42.954935+00
2272d9cf-b83b-420f-a19c-dc2118f2db19	24f35296-c494-46c5-9dd7-4ec140ac0a82	100	\N	2026-12-17 02:32:03.303657+00
72ea782c-806c-48da-8d1d-5d5c8fea9351	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
bf7c7ee3-d0db-4353-b64b-3fa43c1639ff	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-10-24 10:24:46.208668+00
97f3dd1a-c32a-41a5-9fb6-23062a40ff67	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-10-04 11:19:17.874306+00
a1b2c3d4-e5f6-7890-a1b2-c3d4e5f67890	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
b2c3d4e5-f6a7-8901-b2c3-d4e5f6a78901	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
c3d4e5f6-a7b8-9012-c3d4-e5f6a7b89012	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
d4e5f6a7-b8c9-0123-d4e5-f6a7b8c90123	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
e5f6a7b8-c9d0-1234-e5f6-a7b8c9d01234	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
f6a7b8c9-d0e1-2345-f6a7-b8c9d0e12345	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
a7b8c9d0-e1f2-3456-a7b8-c9d0e1f23456	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
b8c9d0e1-f2a3-4567-b8c9-d0e1f2a34567	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
c9d0e1f2-a3b4-5678-c9d0-e1f2a3b45678	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
d0e1f2a3-b4c5-6789-d0e1-f2a3b4c56789	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
e1f2a3b4-c5d6-7890-e1f2-a3b4c5d67890	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
f2a3b4c5-d6e7-8901-f2a3-b4c5d6e78901	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
a3b4c5d6-e7f8-9012-a3b4-c5d6e7f89012	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
b4c5d6e7-f8a9-0123-b4c5-d6e7f8a90123	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
c5d6e7f8-a9b0-1234-c5d6-e7f8a9b01234	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
d6e7f8a9-b0c1-2345-d6e7-f8a9b0c12345	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
e7f8a9b0-c1d2-3456-e7f8-a9b0c1d23456	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
f8a9b0c1-d2e3-4567-f8a9-b0c1d2e34567	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
a9b0c1d2-e3f4-5678-a9b0-c1d2e3f45678	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
b0c1d2e3-f4a5-6789-b0c1-d2e3f4a56789	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2025-11-26 09:18:52.668932+00
d17e1038-d806-491a-ab11-1fc6cb20d1d7	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
141dbe25-88a7-4219-a680-5cc2601a88cc	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
6e7df233-4a39-4780-86c5-0e9d2cfaba98	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
c133bb4a-fa68-43a6-8871-b12ae3e01128	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
72ea782c-806c-48da-8d1d-5d5c8fea9351	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
bf7c7ee3-d0db-4353-b64b-3fa43c1639ff	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
97f3dd1a-c32a-41a5-9fb6-23062a40ff67	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
4c0b79b9-9431-4ebb-8119-e33079e927f9	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
b2c3d4e5-f6a7-8901-b2c3-d4e5f6a78901	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
c3d4e5f6-a7b8-9012-c3d4-e5f6a7b89012	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
d4e5f6a7-b8c9-0123-d4e5-f6a7b8c90123	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
e5f6a7b8-c9d0-1234-e5f6-a7b8c9d01234	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
f6a7b8c9-d0e1-2345-f6a7-b8c9d0e12345	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
a7b8c9d0-e1f2-3456-a7b8-c9d0e1f23456	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
b8c9d0e1-f2a3-4567-b8c9-d0e1f2a34567	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
c9d0e1f2-a3b4-5678-c9d0-e1f2a3b45678	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
d0e1f2a3-b4c5-6789-d0e1-f2a3b4c56789	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
f2a3b4c5-d6e7-8901-f2a3-b4c5d6e78901	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
a3b4c5d6-e7f8-9012-a3b4-c5d6e7f89012	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
b4c5d6e7-f8a9-0123-b4c5-d6e7f8a90123	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
c5d6e7f8-a9b0-1234-c5d6-e7f8a9b01234	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
f8a9b0c1-d2e3-4567-f8a9-b0c1d2e34567	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
a9b0c1d2-e3f4-5678-a9b0-c1d2e3f45678	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
b0c1d2e3-f4a5-6789-b0c1-d2e3f4a56789	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 09:19:49.760138+00
d6e7f8a9-b0c1-2345-d6e7-f8a9b0c12345	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 11:32:50.613095+00
a1b2c3d4-e5f6-7890-a1b2-c3d4e5f67890	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 11:32:50.620222+00
e1f2a3b4-c5d6-7890-e1f2-a3b4c5d67890	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2025-11-26 11:32:50.627137+00
6e7df233-4a39-4780-86c5-0e9d2cfaba98	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2026-12-17 03:08:41.59196+00
c133bb4a-fa68-43a6-8871-b12ae3e01128	f7816c42-9d8c-4ac5-bd89-aea043049ff4	100	\N	2026-12-17 03:09:05.808765+00
c4ebf2f3-2680-4523-95bf-d1d64766838e	a8df7902-c486-4164-ae33-6c787ed147ce	100	\N	2026-12-17 02:02:39.563507+00
566d1116-da63-4933-adfa-cd6e1f4ee725	2d4c3a25-6f0e-4cb4-8c64-753cb4979dea	100	\N	2026-12-17 02:04:40.607077+00
0859fbeb-b3bf-4693-80e9-0a9e6f6d6068	587a3bb3-acc7-4f96-901f-91d6ea93c480	100	\N	2026-12-17 02:16:54.834316+00
e7f8a9b0-c1d2-3456-e7f8-a9b0c1d23456	649847b6-3def-4a78-bbe1-f480b4bbbfaf	100	\N	2026-12-17 02:22:13.520314+00
\.


--
-- Data for Name: products; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.products (id, product_name, description, price, is_active, created_at, updated_at, product_type, category, image_url) FROM stdin;
d17e1038-d806-491a-ab11-1fc6cb20d1d7	Găng tay y tế Latex	\N	80000.00	t	2025-10-06 03:27:01.640888+00	2025-10-06 03:27:01.640888+00	SUPPLY	\N	\N
141dbe25-88a7-4219-a680-5cc2601a88cc	Găng tay y tế Latex Vglove	\N	90000.00	t	2025-10-06 03:33:12.406121+00	2025-10-06 03:33:12.406121+00	SUPPLY	\N	\N
6e7df233-4a39-4780-86c5-0e9d2cfaba98	Gạc y tế tiệt trùng Bảo Thạch	\N	12000.00	t	2025-10-06 03:33:15.623158+00	2025-10-06 03:33:15.623158+00	SUPPLY	\N	\N
c133bb4a-fa68-43a6-8871-b12ae3e01128	Cồn 70 độ Vĩnh Phúc	\N	25000.00	t	2025-10-06 03:33:18.275922+00	2025-10-06 03:33:18.275922+00	SUPPLY	\N	\N
72ea782c-806c-48da-8d1d-5d5c8fea9351	Thuốc ho Prospan	\N	75000.00	t	2025-10-06 03:27:42.670625+00	2025-10-28 14:41:32.619626+00	MEDICINE	Hô hấp	\N
bf7c7ee3-d0db-4353-b64b-3fa43c1639ff	Vitamin C 500mg	\N	55000.00	t	2025-10-06 03:32:57.156052+00	2025-10-28 14:41:56.475177+00	MEDICINE	Thực phẩm chức năng	\N
97f3dd1a-c32a-41a5-9fb6-23062a40ff67	Thuốc kháng sinh	\N	10000.00	t	2025-10-02 10:28:35.507242+00	2025-10-28 14:40:33.938915+00	MEDICINE	Phổ thông	\N
4c0b79b9-9431-4ebb-8119-e33079e927f9	Thuốc giảm đau Paracetamol 500mg	\N	30000.00	t	2025-10-02 08:15:12.810503+00	2025-10-28 09:49:37.869551+00	MEDICINE	Phổ thông	\N
b2c3d4e5-f6a7-8901-b2c3-d4e5f6a78901	Khẩu trang y tế 4 lớp N95	\N	120000.00	t	2025-11-03 13:10:02.123456+00	2025-11-03 13:10:02.123456+00	SUPPLY	\N	\N
c3d4e5f6-a7b8-9012-c3d4-e5f6a7b89012	Nước muối sinh lý Natri Clorid 0.9%	\N	15000.00	t	2025-11-03 13:10:03.123456+00	2025-11-03 13:10:03.123456+00	SUPPLY	\N	\N
d4e5f6a7-b8c9-0123-d4e5-f6a7b8c90123	Bơm kim tiêm Vinahankook 5ml/cc	\N	200000.00	t	2025-11-03 13:10:04.123456+00	2025-11-03 13:10:04.123456+00	SUPPLY	\N	\N
e5f6a7b8-c9d0-1234-e5f6-a7b8c9d01234	Bông y tế Bạch Tuyết	\N	70000.00	t	2025-11-03 13:10:05.123456+00	2025-11-03 13:10:05.123456+00	SUPPLY	\N	\N
f6a7b8c9-d0e1-2345-f6a7-b8c9d0e12345	Nhiệt kế điện tử Omron MC-246	\N	95000.00	t	2025-11-03 13:10:06.123456+00	2025-11-03 13:10:06.123456+00	SUPPLY	\N	\N
a7b8c9d0-e1f2-3456-a7b8-c9d0e1f23456	Máy đo huyết áp Omron HEM-7121	\N	750000.00	t	2025-11-03 13:10:07.123456+00	2025-11-03 13:10:07.123456+00	SUPPLY	\N	\N
b8c9d0e1-f2a3-4567-b8c9-d0e1f2a34567	Que thử thai Quickstick	\N	15000.00	t	2025-11-03 13:10:08.123456+00	2025-11-03 13:10:08.123456+00	SUPPLY	\N	\N
c9d0e1f2-a3b4-5678-c9d0-e1f2a3b45678	Găng tay y tế Nitrile (không bột)	\N	110000.00	t	2025-11-03 13:10:09.123456+00	2025-11-03 13:10:09.123456+00	SUPPLY	\N	\N
d0e1f2a3-b4c5-6789-d0e1-f2a3b4c56789	Povidine 10% (Thuốc sát trùng)	\N	18000.00	t	2025-11-03 13:10:10.123456+00	2025-11-03 13:10:10.123456+00	SUPPLY	\N	\N
5becab69-8dd0-4623-9d43-2c788d87387b	thuốc ho astex	\N	45000.00	t	2025-12-29 07:21:42.422724+00	2025-12-29 07:21:44.363201+00	MEDICINE	Hô hấp 	\N
f2a3b4c5-d6e7-8901-f2a3-b4c5d6e78901	Oresol 245 (Bù nước)	\N	40000.00	t	2025-11-03 13:11:02.123456+00	2025-11-03 13:11:02.123456+00	MEDICINE	Tiêu hóa	\N
a3b4c5d6-e7f8-9012-a3b4-c5d6e7f89012	Thuốc nhỏ mắt V.Rohto New	\N	48000.00	t	2025-11-03 13:11:03.123456+00	2025-11-03 13:11:03.123456+00	MEDICINE	Mắt/Tai/Mũi	\N
b4c5d6e7-f8a9-0123-b4c5-d6e7f8a90123	Thuốc xịt mũi Xisat (Người lớn)	\N	32000.00	t	2025-11-03 13:11:04.123456+00	2025-11-03 13:11:04.123456+00	MEDICINE	Mắt/Tai/Mũi	\N
c5d6e7f8-a9b0-1234-c5d6-e7f8a9b01234	Kem bôi da Kedermfa (Trị nấm)	\N	12000.00	t	2025-11-03 13:11:05.123456+00	2025-11-03 13:11:05.123456+00	MEDICINE	Da liễu	\N
d6e7f8a9-b0c1-2345-d6e7-f8a9b0c12345	Atorvastatin 20mg (Hạ mỡ máu)	\N	150000.00	t	2025-11-03 13:11:06.123456+00	2025-11-03 13:11:06.123456+00	MEDICINE	Tim mạch	\N
e7f8a9b0-c1d2-3456-e7f8-a9b0c1d23456	Amlodipin 5mg (Huyết áp)	\N	80000.00	t	2025-11-03 13:11:07.123456+00	2025-11-03 13:11:07.123456+00	MEDICINE	Tim mạch	\N
f8a9b0c1-d2e3-4567-f8a9-b0c1d2e34567	Canxi Corbiere (Ống uống)	\N	180000.00	t	2025-11-03 13:11:08.123456+00	2025-11-03 13:11:08.123456+00	MEDICINE	Thực phẩm chức năng	\N
a9b0c1d2-e3f4-5678-a9b0-c1d2e3f45678	Fevit (Bổ sung sắt)	\N	65000.00	t	2025-11-03 13:11:09.123456+00	2025-11-03 13:11:09.123456+00	MEDICINE	Thực phẩm chức năng	\N
b0c1d2e3-f4a5-6789-b0c1-d2e3f4a56789	Men vi sinh Enterogermina	\N	140000.00	t	2025-11-03 13:11:10.123456+00	2025-11-03 13:11:10.123456+00	MEDICINE	Tiêu hóa	\N
a1b2c3d4-e5f6-7890-a1b2-c3d4e5f67890	Băng cá nhân Urgo	\N	45000.00	t	2025-11-03 13:10:01.123456+00	2025-12-29 06:59:54.814275+00	SUPPLY	\N	\N
e1f2a3b4-c5d6-7890-e1f2-a3b4c5d67890	Berberin 10mg Traphaco	\N	15000.00	t	2025-11-03 13:11:01.123456+00	2025-12-29 07:07:13.670504+00	MEDICINE	Tiêu hóa	\N
c4ebf2f3-2680-4523-95bf-d1d64766838e	E2E Medicine 1797472955303	\N	10000.00	t	2026-12-17 02:02:37.34761+00	2026-12-17 02:02:37.34761+00	MEDICINE	E2E	\N
566d1116-da63-4933-adfa-cd6e1f4ee725	E2E Medicine 1797473077396	\N	10000.00	t	2026-12-17 02:04:38.762873+00	2026-12-17 02:04:41.59442+00	MEDICINE	E2E	\N
0859fbeb-b3bf-4693-80e9-0a9e6f6d6068	E2E Medicine 1797473809477	\N	10000.00	t	2026-12-17 02:16:51.409183+00	2026-12-17 02:16:56.757544+00	MEDICINE	E2E	\N
2272d9cf-b83b-420f-a19c-dc2118f2db19	E2E Medicine 1797474712729	\N	10000.00	t	2026-12-17 02:32:01.379507+00	2026-12-17 02:32:04.276465+00	MEDICINE	E2E	\N
\.


--
-- Data for Name: protocol_services; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.protocol_services (protocol_id, service_id) FROM stdin;
ab60ec0f-1f57-49a6-827f-4b0016fba023	fffa8048-011a-4cf1-aa37-6194bba43ac1
1062a1e8-b384-4b3f-80d7-d0cd684df442	41dd5a2d-a6fc-498b-94d8-86223599a83b
789cf86f-4d3f-41ac-b820-2ebd23a03145	430d0908-312c-4029-8d45-71beb0bff72e
b48bc5c2-ba47-4480-8312-ea63a71657be	06cc2279-e5fd-4bbc-bc6a-3a7fbf83bdb7
e140e3d0-d654-49ac-93e9-c6b87c9cef2c	1f66700f-23ef-4a14-87f2-85001e46e572
\.


--
-- Data for Name: protocols; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.protocols (id, protocol_name, description, total_sessions, price, is_active, created_at, updated_at) FROM stdin;
ab60ec0f-1f57-49a6-827f-4b0016fba023	Liệu trình trị mụn chuyên sâu	\N	5	2500000.00	t	2025-10-12 09:39:52.87951+00	2025-10-12 09:39:52.87951+00
1062a1e8-b384-4b3f-80d7-d0cd684df442	E2E Protocol 1797472955303	\N	2	300000.00	t	2026-12-17 02:02:37.572015+00	2026-12-17 02:02:37.572015+00
789cf86f-4d3f-41ac-b820-2ebd23a03145	E2E Protocol 1797473077396	\N	2	300000.00	t	2026-12-17 02:04:38.909698+00	2026-12-17 02:04:38.909698+00
b48bc5c2-ba47-4480-8312-ea63a71657be	E2E Protocol 1797473809477	\N	2	300000.00	t	2026-12-17 02:16:51.683708+00	2026-12-17 02:16:51.683708+00
e140e3d0-d654-49ac-93e9-c6b87c9cef2c	E2E Protocol 1797474712729	\N	2	300000.00	t	2026-12-17 02:32:01.530606+00	2026-12-17 02:32:01.530606+00
\.


--
-- Data for Name: service_materials; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.service_materials (service_id, product_id, quantity_consumed) FROM stdin;
1d2d4f7f-4391-473c-a03a-3fb7bd41e6b8	141dbe25-88a7-4219-a680-5cc2601a88cc	2
fffa8048-011a-4cf1-aa37-6194bba43ac1	6e7df233-4a39-4780-86c5-0e9d2cfaba98	1
91fd3ee3-060f-4957-b7f9-b983e01c4d4d	c133bb4a-fa68-43a6-8871-b12ae3e01128	2
a1b2c3d4-0007-4f11-9af1-d1c5eabc2007	6e7df233-4a39-4780-86c5-0e9d2cfaba98	1
a1b2c3d4-0007-4f11-9af1-d1c5eabc2007	d17e1038-d806-491a-ab11-1fc6cb20d1d7	2
a1b2c3d4-0007-4f11-9af1-d1c5eabc2007	141dbe25-88a7-4219-a680-5cc2601a88cc	1
41dd5a2d-a6fc-498b-94d8-86223599a83b	c4ebf2f3-2680-4523-95bf-d1d64766838e	1
430d0908-312c-4029-8d45-71beb0bff72e	566d1116-da63-4933-adfa-cd6e1f4ee725	1
06cc2279-e5fd-4bbc-bc6a-3a7fbf83bdb7	0859fbeb-b3bf-4693-80e9-0a9e6f6d6068	1
1f66700f-23ef-4a14-87f2-85001e46e572	2272d9cf-b83b-420f-a19c-dc2118f2db19	1
\.


--
-- Data for Name: services; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.services (id, service_name, description, price, is_active, created_at, updated_at) FROM stdin;
91fd3ee3-060f-4957-b7f9-b983e01c4d4d	Khám Răng Tổng Quát	\N	250000.00	t	2025-09-30 15:16:12.50951+00	2025-09-30 15:16:12.50951+00
fffa8048-011a-4cf1-aa37-6194bba43ac1	Khám Chân	\N	550000.00	t	2025-09-30 15:16:48.357097+00	2025-09-30 15:16:48.357097+00
1d2d4f7f-4391-473c-a03a-3fb7bd41e6b8	Khám hói tóc	\N	500000.00	t	2025-10-03 03:34:32.260559+00	2025-10-03 03:34:32.260559+00
9b28db0b-bf94-40b0-b7dc-067eee92bdea	Phục hồi da	\N	1000000.00	t	2025-10-13 07:42:15.06225+00	2025-10-13 07:42:15.06225+00
a1b2c3d4-0001-4f11-9af1-d1c5eabc2001	Khám Da Liễu Tổng Quát	\N	350000.00	t	2025-12-10 07:26:18.864013+00	2025-12-10 07:26:18.864013+00
a1b2c3d4-0002-4f11-9af1-d1c5eabc2002	Khám Tai Mũi Họng	\N	400000.00	t	2025-12-10 07:26:18.864013+00	2025-12-10 07:26:18.864013+00
a1b2c3d4-0003-4f11-9af1-d1c5eabc2003	Điều Trị Mụn Chuyên Sâu	\N	1200000.00	t	2025-12-10 07:26:18.864013+00	2025-12-10 07:26:18.864013+00
a1b2c3d4-0004-4f11-9af1-d1c5eabc2004	Massage Thư Giãn Toàn Thân	\N	600000.00	t	2025-12-10 07:26:18.864013+00	2025-12-10 07:26:18.864013+00
a1b2c3d4-0005-4f11-9af1-d1c5eabc2005	Tẩy Trắng Răng	\N	1500000.00	t	2025-12-10 07:26:18.864013+00	2025-12-10 07:26:18.864013+00
a1b2c3d4-0006-4f11-9af1-d1c5eabc2006	Khám Tim Mạch	\N	800000.00	t	2025-12-10 07:26:18.864013+00	2025-12-10 07:26:18.864013+00
a1b2c3d4-0007-4f11-9af1-d1c5eabc2007	Chụp X-Quang	\N	300000.00	t	2025-12-10 07:26:18.864013+00	2025-12-10 07:26:18.864013+00
a1b2c3d4-0008-4f11-9af1-d1c5eabc2008	Khám Nội Tổng Quát	\N	700000.00	t	2025-12-10 07:26:18.864013+00	2025-12-10 07:26:18.864013+00
a1b2c3d4-0009-4f11-9af1-d1c5eabc2009	Điều Trị Dị Ứng	\N	900000.00	t	2025-12-10 07:26:18.864013+00	2025-12-10 07:26:18.864013+00
a1b2c3d4-0010-4f11-9af1-d1c5eabc2010	Lấy Cao Răng	\N	300000.00	f	2025-12-10 07:26:18.864013+00	2025-12-30 15:14:58.611161+00
41dd5a2d-a6fc-498b-94d8-86223599a83b	E2E Consultation 1797472955303	\N	150000.00	t	2026-12-17 02:02:37.503587+00	2026-12-17 02:02:37.503587+00
430d0908-312c-4029-8d45-71beb0bff72e	E2E Consultation 1797473077396	\N	150000.00	t	2026-12-17 02:04:38.861831+00	2026-12-17 02:04:38.861831+00
06cc2279-e5fd-4bbc-bc6a-3a7fbf83bdb7	E2E Consultation 1797473809477	\N	150000.00	t	2026-12-17 02:16:51.594407+00	2026-12-17 02:16:51.594407+00
1f66700f-23ef-4a14-87f2-85001e46e572	E2E Consultation 1797474712729	\N	150000.00	t	2026-12-17 02:32:01.483249+00	2026-12-17 02:32:01.483249+00
\.


--
-- Name: chat_message_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.chat_message_id_seq', 22, true);


--
-- Name: chat_participant_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.chat_participant_id_seq', 40, true);


--
-- Name: chat_room_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.chat_room_id_seq', 20, true);


--
-- Name: appointments appointments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.appointments
    ADD CONSTRAINT appointments_pkey PRIMARY KEY (id);


--
-- Name: bill_lines bill_lines_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bill_lines
    ADD CONSTRAINT bill_lines_pkey PRIMARY KEY (id);


--
-- Name: bills bills_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bills
    ADD CONSTRAINT bills_pkey PRIMARY KEY (id);


--
-- Name: branches branches_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.branches
    ADD CONSTRAINT branches_pkey PRIMARY KEY (id);


--
-- Name: chat_message chat_message_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_message
    ADD CONSTRAINT chat_message_pkey PRIMARY KEY (id);


--
-- Name: chat_participant chat_participant_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_participant
    ADD CONSTRAINT chat_participant_pkey PRIMARY KEY (id);


--
-- Name: chat_room chat_room_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_room
    ADD CONSTRAINT chat_room_pkey PRIMARY KEY (id);


--
-- Name: contact_messages contact_messages_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contact_messages
    ADD CONSTRAINT contact_messages_pkey PRIMARY KEY (id);


--
-- Name: diagnosis_templates diagnosis_templates_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diagnosis_templates
    ADD CONSTRAINT diagnosis_templates_pkey PRIMARY KEY (id);


--
-- Name: doctor_profiles doctor_profiles_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.doctor_profiles
    ADD CONSTRAINT doctor_profiles_pkey PRIMARY KEY (user_id);


--
-- Name: inventory inventory_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inventory
    ADD CONSTRAINT inventory_pkey PRIMARY KEY (product_id, branch_id);


--
-- Name: medical_record_services medical_record_services_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.medical_record_services
    ADD CONSTRAINT medical_record_services_pkey PRIMARY KEY (medical_record_id, service_id);


--
-- Name: medical_records medical_records_appointment_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.medical_records
    ADD CONSTRAINT medical_records_appointment_id_key UNIQUE (appointment_id);


--
-- Name: medical_records medical_records_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.medical_records
    ADD CONSTRAINT medical_records_pkey PRIMARY KEY (id);


--
-- Name: patient_profiles patient_profiles_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.patient_profiles
    ADD CONSTRAINT patient_profiles_pkey PRIMARY KEY (user_id);


--
-- Name: payments payments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_pkey PRIMARY KEY (id);


--
-- Name: prescription_items prescription_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.prescription_items
    ADD CONSTRAINT prescription_items_pkey PRIMARY KEY (id);


--
-- Name: prescription_template_items prescription_template_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.prescription_template_items
    ADD CONSTRAINT prescription_template_items_pkey PRIMARY KEY (id);


--
-- Name: products products_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_pkey PRIMARY KEY (id);


--
-- Name: protocol_services protocol_services_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.protocol_services
    ADD CONSTRAINT protocol_services_pkey PRIMARY KEY (protocol_id, service_id);


--
-- Name: protocol_tracking protocol_tracking_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.protocol_tracking
    ADD CONSTRAINT protocol_tracking_pkey PRIMARY KEY (id);


--
-- Name: protocols protocols_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.protocols
    ADD CONSTRAINT protocols_pkey PRIMARY KEY (id);


--
-- Name: reviews reviews_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reviews
    ADD CONSTRAINT reviews_pkey PRIMARY KEY (id);


--
-- Name: service_materials service_materials_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_materials
    ADD CONSTRAINT service_materials_pkey PRIMARY KEY (service_id, product_id);


--
-- Name: services services_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.services
    ADD CONSTRAINT services_pkey PRIMARY KEY (id);


--
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- Name: users users_phone_number_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_phone_number_key UNIQUE (phone_number);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: idx_bill_lines_bill_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_bill_lines_bill_id ON public.bill_lines USING btree (bill_id);


--
-- Name: idx_bills_branch_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_bills_branch_id ON public.bills USING btree (branch_id);


--
-- Name: idx_bills_patient_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_bills_patient_id ON public.bills USING btree (patient_id);


--
-- Name: idx_chat_message_room_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_chat_message_room_created ON public.chat_message USING btree (room_id, created_at DESC);


--
-- Name: appointments appointments_branch_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.appointments
    ADD CONSTRAINT appointments_branch_id_fkey FOREIGN KEY (branch_id) REFERENCES public.branches(id);


--
-- Name: appointments appointments_doctor_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.appointments
    ADD CONSTRAINT appointments_doctor_id_fkey FOREIGN KEY (doctor_id) REFERENCES public.users(id);


--
-- Name: appointments appointments_patient_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.appointments
    ADD CONSTRAINT appointments_patient_id_fkey FOREIGN KEY (patient_id) REFERENCES public.users(id);


--
-- Name: appointments appointments_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.appointments
    ADD CONSTRAINT appointments_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id);


--
-- Name: bill_lines bill_lines_bill_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bill_lines
    ADD CONSTRAINT bill_lines_bill_id_fkey FOREIGN KEY (bill_id) REFERENCES public.bills(id) ON DELETE CASCADE;


--
-- Name: doctor_profiles fk_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.doctor_profiles
    ADD CONSTRAINT fk_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: inventory inventory_branch_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inventory
    ADD CONSTRAINT inventory_branch_id_fkey FOREIGN KEY (branch_id) REFERENCES public.branches(id);


--
-- Name: inventory inventory_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inventory
    ADD CONSTRAINT inventory_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id);


--
-- Name: medical_record_services medical_record_services_medical_record_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.medical_record_services
    ADD CONSTRAINT medical_record_services_medical_record_id_fkey FOREIGN KEY (medical_record_id) REFERENCES public.medical_records(id);


--
-- Name: medical_records medical_records_appointment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.medical_records
    ADD CONSTRAINT medical_records_appointment_id_fkey FOREIGN KEY (appointment_id) REFERENCES public.appointments(id);


--
-- Name: patient_profiles patient_profiles_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.patient_profiles
    ADD CONSTRAINT patient_profiles_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: payments payments_appointment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_appointment_id_fkey FOREIGN KEY (appointment_id) REFERENCES public.appointments(id);


--
-- Name: prescription_items prescription_items_medical_record_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.prescription_items
    ADD CONSTRAINT prescription_items_medical_record_id_fkey FOREIGN KEY (medical_record_id) REFERENCES public.medical_records(id);


--
-- Name: prescription_template_items prescription_template_items_template_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.prescription_template_items
    ADD CONSTRAINT prescription_template_items_template_id_fkey FOREIGN KEY (template_id) REFERENCES public.diagnosis_templates(id);


--
-- Name: protocol_services protocol_services_protocol_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.protocol_services
    ADD CONSTRAINT protocol_services_protocol_id_fkey FOREIGN KEY (protocol_id) REFERENCES public.protocols(id);


--
-- Name: protocol_services protocol_services_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.protocol_services
    ADD CONSTRAINT protocol_services_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id);


--
-- Name: reviews reviews_appointment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reviews
    ADD CONSTRAINT reviews_appointment_id_fkey FOREIGN KEY (appointment_id) REFERENCES public.appointments(id);


--
-- Name: reviews reviews_patient_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reviews
    ADD CONSTRAINT reviews_patient_id_fkey FOREIGN KEY (patient_id) REFERENCES public.users(id);


--
-- Name: service_materials service_materials_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_materials
    ADD CONSTRAINT service_materials_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id);


--
-- Name: service_materials service_materials_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_materials
    ADD CONSTRAINT service_materials_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id);


--
-- Name: users users_branch_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_branch_id_fkey FOREIGN KEY (branch_id) REFERENCES public.branches(id);


--
-- PostgreSQL database dump complete
--

\unrestrict o6WI7izVrZftrbZdQOc04L5O1xuoDmEg33vNy7XgJyN0m6UjF7JZba5jpjGDXNQ

