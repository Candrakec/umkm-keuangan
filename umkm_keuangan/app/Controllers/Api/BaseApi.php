<?php

namespace App\Controllers\Api;

use CodeIgniter\RESTful\ResourceController;

/**
 * Dasar semua controller API.
 * Format respons: { status: bool, message: string, data: mixed, errors: object|null }
 */
class BaseApi extends ResourceController
{
    protected $format = 'json';

    protected function ok($data = null, string $message = 'OK', int $code = 200)
    {
        return $this->respond([
            'status'  => true,
            'message' => $message,
            'data'    => $data,
        ], $code);
    }

    protected function bad(string $message, int $code = 400, ?array $errors = null)
    {
        return $this->respond([
            'status'  => false,
            'message' => $message,
            'errors'  => $errors,
        ], $code);
    }

    /** Body JSON sebagai array (fallback ke POST biasa). */
    protected function input(): array
    {
        $json = $this->request->getJSON(true);

        return is_array($json) ? $json : ($this->request->getPost() ?? []);
    }

    /** User yang sedang login lewat access token Shield. */
    protected function currentUser()
    {
        return auth('tokens')->user();
    }

    protected function userId(): int
    {
        return (int) $this->currentUser()->id;
    }
}
