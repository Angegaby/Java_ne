# API Endpoint List

Base URL: `http://localhost:8080/api/v1`

## Auth (Public)
| Method | Endpoint | Role |
|--------|----------|------|
| POST | /auth/login | Public |
| POST | /auth/customer/register | Public (sends OTP) |
| POST | /auth/customer/verify-otp | Public (completes registration) |

## Users
| Method | Endpoint | Role |
|--------|----------|------|
| POST | /users | ADMIN |
| PUT | /users/{id} | ADMIN |
| GET | /users/{id} | ADMIN |
| GET | /users | ADMIN |
| DELETE | /users/{id} | ADMIN |

## Customers
| Method | Endpoint | Role |
|--------|----------|------|
| POST | /customers | ADMIN, OPERATOR |
| PUT | /customers/{id} | ADMIN, OPERATOR |
| GET | /customers/{id} | ADMIN, OPERATOR, FINANCE, CUSTOMER |
| GET | /customers | ADMIN, OPERATOR, FINANCE, CUSTOMER |
| DELETE | /customers/{id} | ADMIN |

## Meters
| Method | Endpoint | Role |
|--------|----------|------|
| POST | /meters | ADMIN, OPERATOR |
| PUT | /meters/{id} | ADMIN, OPERATOR |
| GET | /meters/{id} | ADMIN, OPERATOR, FINANCE, CUSTOMER |
| GET | /meters | ADMIN, OPERATOR, FINANCE, CUSTOMER |
| DELETE | /meters/{id} | ADMIN |

## Meter Readings
| Method | Endpoint | Role |
|--------|----------|------|
| POST | /meter-readings | ADMIN, OPERATOR |
| GET | /meter-readings/{id} | ADMIN, OPERATOR, FINANCE |
| GET | /meter-readings | ADMIN, OPERATOR, FINANCE |

## Tariffs
| Method | Endpoint | Role |
|--------|----------|------|
| POST | /tariffs | ADMIN |
| PUT | /tariffs/{id} | ADMIN |
| GET | /tariffs/{id} | ADMIN, FINANCE |
| GET | /tariffs | ADMIN, FINANCE |

## Bills
| Method | Endpoint | Role |
|--------|----------|------|
| POST | /bills/generate | ADMIN, FINANCE, OPERATOR |
| PATCH | /bills/{id}/approve | ADMIN, FINANCE |
| GET | /bills/{id} | ADMIN, FINANCE, OPERATOR, CUSTOMER |
| GET | /bills | ADMIN, FINANCE, OPERATOR, CUSTOMER |

## Payments
| Method | Endpoint | Role |
|--------|----------|------|
| POST | /payments | ADMIN, FINANCE |
| GET | /payments/{id} | ADMIN, FINANCE, CUSTOMER |
| GET | /payments | ADMIN, FINANCE, CUSTOMER |

## Notifications
| Method | Endpoint | Role |
|--------|----------|------|
| GET | /notifications/{id} | ADMIN, FINANCE, CUSTOMER |
| GET | /notifications | ADMIN, FINANCE, CUSTOMER |
| PATCH | /notifications/{id}/send | ADMIN, FINANCE |

## Common Query Params
- `page`, `size`, `sort` for pagination
- `keyword`, `status`, `from`, `to` where applicable
