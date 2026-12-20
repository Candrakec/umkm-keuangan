<?php

namespace App\Controllers\Api;

use App\Models\BusinessModel;
use App\Models\UserProfileModel;
use CodeIgniter\Shield\Entities\User;

class AuthController extends BaseApi
{
    public function register()
    {
        $data = $this->input();

        $rules = [
            'name'             => 'required|min_length[3]|max_length[100]',
            'email'            => 'required|valid_email|is_unique[auth_identities.secret]',
            'phone'            => 'required|min_length[8]|max_length[20]|is_unique[user_profiles.phone]',
            'password'         => 'required|min_length[8]|regex_match[/^(?=.*[A-Za-z])(?=.*\d).+$/]',
            'password_confirm' => 'required|matches[password]',
        ];
        $messages = [
            'password' => ['regex_match' => 'Password harus mengandung huruf dan angka.'],
            'email'    => ['is_unique' => 'Email sudah terdaftar.'],
            'phone'    => ['is_unique' => 'No. HP sudah terdaftar.'],
        ];

        if (! $this->validateData($data, $rules, $messages)) {
            return $this->bad(
                array_values($this->validator->getErrors())[0] ?? 'Data tidak valid',
                422,
                $this->validator->getErrors()
            );
        }

        $db    = db_connect();
        $users = auth()->getProvider();

        $db->transStart();

        $username = preg_replace('/[^a-zA-Z0-9.]/', '', $data['phone']);

        $user = new User([
            'username' => substr($username, 0, 30),
            'email'    => $data['email'],
            'password' => $data['password'],
        ]);
        $users->save($user);
        $user = $users->findById($users->getInsertID());
        $users->addToDefaultGroup($user);

        (new UserProfileModel())->insert([
            'user_id'   => $user->id,
            'full_name' => $data['name'],
            'phone'     => $data['phone'],
        ]);

        $db->transComplete();

        if (! $db->transStatus()) {
            return $this->bad('Gagal membuat akun', 500);
        }

        $token = $user->generateAccessToken('android-app')->raw_token;

        return $this->ok($this->payload($user, $token), 'Pendaftaran berhasil', 201);
    }

    public function login()
    {
        $data     = $this->input();
        $login    = trim($data['login'] ?? '');
        $password = $data['password'] ?? '';

        if ($login === '' || $password === '') {
            return $this->bad('Email/No. HP dan password wajib diisi', 422);
        }

        $users = auth()->getProvider();
        $email = $login;

        // Login memakai nomor HP -> cari email-nya
        if (! str_contains($login, '@')) {
            $profile = (new UserProfileModel())->where('phone', $login)->first();
            if (! $profile) {
                return $this->bad('Akun tidak ditemukan atau password salah', 401);
            }
            $u = $users->findById($profile['user_id']);
            if (! $u) {
                return $this->bad('Akun tidak ditemukan atau password salah', 401);
            }
            $email = $u->email;
        }

        // Validasi kredensial lewat Shield (tanpa membuat session)
        $result = auth('session')->check([
            'email'    => $email,
            'password' => $password,
        ]);

        if (! $result->isOK()) {
            return $this->bad('Akun tidak ditemukan atau password salah', 401);
        }

        $user = $result->extraInfo();
        $user->revokeAllAccessTokens();
        $token = $user->generateAccessToken('android-app')->raw_token;

        return $this->ok($this->payload($user, $token), 'Login berhasil');
    }

    public function logout()
    {
        $this->currentUser()->revokeAllAccessTokens();

        return $this->ok(null, 'Logout berhasil');
    }

    public function profile()
    {
        return $this->ok($this->payload($this->currentUser(), null));
    }

    /** Simpan / ubah nama usaha (halaman "Lengkapi Profil Usaha"). */
    public function saveBusiness()
    {
        $data = $this->input();

        if (! $this->validateData($data, ['business_name' => 'required|min_length[2]|max_length[150]'])) {
            return $this->bad('Nama usaha wajib diisi (min. 2 karakter)', 422, $this->validator->getErrors());
        }

        $model = new BusinessModel();
        $uid   = $this->userId();
        $row   = $model->where('user_id', $uid)->first();

        if ($row) {
            $model->update($row['id'], ['name' => $data['business_name']]);
        } else {
            $model->insert(['user_id' => $uid, 'name' => $data['business_name']]);
        }

        return $this->ok(['name' => $data['business_name']], 'Profil usaha disimpan');
    }

    private function payload($user, ?string $token): array
    {
        $profile  = (new UserProfileModel())->where('user_id', $user->id)->first();
        $business = (new BusinessModel())->where('user_id', $user->id)->first();

        return [
            'token'        => $token,
            'user'         => [
                'id'    => (int) $user->id,
                'name'  => $profile['full_name'] ?? '',
                'email' => $user->email,
                'phone' => $profile['phone'] ?? '',
            ],
            'has_business'  => $business !== null,
            'business_name' => $business['name'] ?? null,
        ];
    }
}
